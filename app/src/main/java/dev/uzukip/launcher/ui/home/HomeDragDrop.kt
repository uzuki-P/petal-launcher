package dev.uzukip.launcher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import dev.uzukip.launcher.model.DragSource
import dev.uzukip.launcher.model.DropTarget
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import kotlin.math.roundToInt

/** What is being dragged and how to draw it. */
data class DragPayload(
    val source: DragSource,
    /** True for folders (they cannot go into folders or onto apps). */
    val isFolder: Boolean,
    /** True for pinned deep shortcuts (home canvas only). */
    val isPinnedShortcut: Boolean = false,
    /** Key of the source's own drop target, so it is never its own target. */
    val sourceKey: String,
    /** Captured at pick-up so the icon still draws after the source has changed. */
    val packageName: String? = null,
    val folderId: String? = null
)

/** How an icon animates after it is released. */
enum class FlightKind { SETTLE, INTO_FOLDER, BACK }

data class IconFlight(
    val id: Long,
    val payload: DragPayload,
    val from: Offset,
    val to: Offset,
    val kind: FlightKind
)

private data class RegisteredTarget(val rect: Rect, val target: DropTarget, val acceptsFolders: Boolean)

/**
 * Shared state for dragging icons around the home screen and dock. All positions are in screen
 * coordinates so drags can start in another window (an open folder dialog).
 */
@Stable
class HomeDragController {
    var payload by mutableStateOf<DragPayload?>(null)
        private set
    var pointer by mutableStateOf(Offset.Zero)
        private set
    var hoverTarget by mutableStateOf<DropTarget?>(null)
        private set
    var hoverKey by mutableStateOf<String?>(null)
        private set

    /** True when releasing now would put the icon inside a folder (existing or new). */
    var hoverAbsorbs by mutableStateOf(false)
        private set

    /** Source keys to keep hidden while their drop animation plays. */
    val hiddenKeys = mutableStateListOf<String>()
    val flights = mutableStateListOf<IconFlight>()

    private var grabOffset = Offset.Zero
    private var originCenter: Offset? = null
    private val targets = mutableMapOf<String, RegisteredTarget>()
    private val sourceRects = mutableMapOf<String, Rect>()
    private var canvasRect: Rect? = null
    private var nextFlightId = 0L

    var onDrop: (DragPayload, DropTarget) -> Unit = { _, _ -> }

    val isDragging: Boolean get() = payload != null

    fun isHidden(key: String): Boolean = payload?.sourceKey == key || key in hiddenKeys

    internal fun registerTarget(key: String, rect: Rect, target: DropTarget, acceptsFolders: Boolean) {
        targets[key] = RegisteredTarget(rect, target, acceptsFolders)
        sourceRects[key] = rect
    }

    internal fun unregisterTarget(key: String) {
        targets.remove(key)
        sourceRects.remove(key)
    }

    internal fun registerCanvas(rect: Rect) {
        canvasRect = rect
    }

    /** Starts a drag. [iconCenter] is where the icon was drawn, so it does not jump under the finger. */
    fun start(payload: DragPayload, screenPointer: Offset, iconCenter: Offset? = null) {
        val center = iconCenter ?: sourceRects[payload.sourceKey]?.iconCenter()
        originCenter = center
        grabOffset = if (center != null) screenPointer - center else Offset.Zero
        pointer = screenPointer
        this.payload = payload
        updateHover()
    }

    fun move(screenPointer: Offset) {
        if (payload == null) return
        pointer = screenPointer
        updateHover()
    }

    fun end() {
        val dragged = payload ?: return
        val target = hoverTarget
        val iconNow = pointer - grabOffset
        payload = null
        hoverTarget = null
        val key = hoverKey
        hoverKey = null
        val absorbs = hoverAbsorbs
        hoverAbsorbs = false
        if (target == null) {
            launchFlight(dragged, iconNow, originCenter ?: iconNow, FlightKind.BACK)
            return
        }
        val destination = when (target) {
            is DropTarget.HomeCanvas -> tileRect(target.col, target.row)?.iconCenter()
            else -> key?.let { targets[it]?.rect?.iconCenter() }
        } ?: iconNow
        launchFlight(dragged, iconNow, destination, if (absorbs) FlightKind.INTO_FOLDER else FlightKind.SETTLE)
        onDrop(dragged, target)
    }

    fun cancel() {
        val dragged = payload ?: return
        val iconNow = pointer - grabOffset
        payload = null
        hoverTarget = null
        hoverKey = null
        hoverAbsorbs = false
        launchFlight(dragged, iconNow, originCenter ?: iconNow, FlightKind.BACK)
    }

    internal fun finishFlight(flight: IconFlight) {
        flights.remove(flight)
        hiddenKeys.remove(flight.payload.sourceKey)
    }

    /** Occupied dock slots register with acceptsFolders = false only when they hold an app. */
    private val occupiedDockKeys = mutableSetOf<String>()

    internal fun setOccupied(key: String, occupied: Boolean) {
        if (occupied) occupiedDockKeys += key else occupiedDockKeys -= key
    }

    private fun targetOccupied(key: String) = key in occupiedDockKeys

    private fun launchFlight(payload: DragPayload, from: Offset, to: Offset, kind: FlightKind) {
        hiddenKeys += payload.sourceKey
        flights += IconFlight(nextFlightId++, payload, from, to, kind)
    }

    private fun updateHover() {
        val dragged = payload ?: return
        val iconCenter = pointer - grabOffset
        val hit = targets.entries
            .filter { (key, t) -> key != dragged.sourceKey && t.rect.contains(iconCenter) }
            .filter { (_, t) -> accepts(dragged, t) }
            .minByOrNull { (_, t) -> (t.rect.center - iconCenter).getDistanceSquared() }
        if (hit != null) {
            hoverKey = hit.key
            hoverTarget = hit.value.target
            hoverAbsorbs = when (hit.value.target) {
                is DropTarget.HomeFolder, is DropTarget.HomeApp -> true
                is DropTarget.DockSlot -> !dragged.isFolder && targetOccupied(hit.key)
                is DropTarget.HomeCanvas -> false
            }
            return
        }
        hoverKey = null
        hoverAbsorbs = false
        hoverTarget = canvasCell(iconCenter)
    }

    private fun accepts(dragged: DragPayload, t: RegisteredTarget): Boolean = when (t.target) {
        is DropTarget.DockSlot -> !dragged.isPinnedShortcut
        is DropTarget.HomeFolder, is DropTarget.HomeApp -> !dragged.isFolder && !dragged.isPinnedShortcut
        is DropTarget.HomeCanvas -> true
    }

    private fun canvasCell(iconCenter: Offset): DropTarget.HomeCanvas? {
        val canvas = canvasRect ?: return null
        if (!canvas.contains(iconCenter)) return null
        val cellW = canvas.width / HomeWidgetItem.GRID_COLUMNS
        val cellH = canvas.height / HomeWidgetItem.GRID_ROWS
        val col = ((iconCenter.x - canvas.left) / cellW - HomeShortcutItem.COL_SPAN / 2f).roundToInt()
            .coerceIn(0, HomeWidgetItem.GRID_COLUMNS - HomeShortcutItem.COL_SPAN)
        val row = ((iconCenter.y - canvas.top) / cellH - HomeShortcutItem.ROW_SPAN / 2f).roundToInt()
            .coerceIn(0, HomeWidgetItem.GRID_ROWS - HomeShortcutItem.ROW_SPAN)
        return DropTarget.HomeCanvas(col, row)
    }

    /** Screen rect of a home tile at the given grid cell. */
    fun tileRect(col: Int, row: Int): Rect? {
        val canvas = canvasRect ?: return null
        val cellW = canvas.width / HomeWidgetItem.GRID_COLUMNS
        val cellH = canvas.height / HomeWidgetItem.GRID_ROWS
        return Rect(
            Offset(canvas.left + col * cellW, canvas.top + row * cellH),
            Size(HomeShortcutItem.COL_SPAN * cellW, HomeShortcutItem.ROW_SPAN * cellH)
        )
    }
}

/** Home tiles draw the icon above a one-line label; aim at the icon, not the tile center. */
private fun Rect.iconCenter(): Offset = if (height > width * 0.9f) Offset(center.x, center.y - height * 0.1f) else center

private fun LayoutCoordinates.screenRect(): Rect = Rect(positionOnScreen(), size.toSize())

/** Registers this element as a place an icon can be dropped. */
fun Modifier.homeDropTarget(
    controller: HomeDragController,
    key: String,
    target: DropTarget,
    acceptsFolders: Boolean = true,
    occupiedByApp: Boolean = false
): Modifier = composed {
    DisposableEffect(controller, key) {
        onDispose { controller.unregisterTarget(key); controller.setOccupied(key, false) }
    }
    androidx.compose.runtime.SideEffect { controller.setOccupied(key, occupiedByApp) }
    val latestTarget by rememberUpdatedState(target)
    onGloballyPositioned { controller.registerTarget(key, it.screenRect(), latestTarget, acceptsFolders) }
}

/** Registers the home canvas, so drops between icons land on the grid cell under the icon. */
fun Modifier.homeDropCanvas(controller: HomeDragController): Modifier =
    onGloballyPositioned { controller.registerCanvas(it.screenRect()) }

/**
 * Tap to open, long-press and release for the action menu, long-press and move to drag.
 * Moving before the long press fires is left to parent gestures (home swipes, dock paging).
 */
fun Modifier.homeDragSource(
    controller: HomeDragController,
    enabled: Boolean = true,
    payload: () -> DragPayload?,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onLongPressHaptic: () -> Unit
): Modifier = composed {
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestPayload by rememberUpdatedState(payload)
    val latestTap by rememberUpdatedState(onTap)
    val latestLongPress by rememberUpdatedState(onLongPress)
    val latestHaptic by rememberUpdatedState(onLongPressHaptic)
    var lifted by remember { mutableStateOf(false) }
    val lift = remember { Animatable(1f) }
    LaunchedEffect(lifted) { lift.animateTo(if (lifted) 1.08f else 1f, tween(120)) }
    this
        .semantics {
            role = Role.Button
            if (enabled) {
                onClick { latestTap(); true }
                onLongClick(label = "Options") { latestLongPress(); true }
            }
        }
        .onGloballyPositioned { coords = it }
        .graphicsLayer { scaleX = lift.value; scaleY = lift.value }
        .then(
            if (!enabled) {
                Modifier
            } else {
                Modifier.pointerInput(controller) {
                    detectTapLongPressDrag(
                        onTap = { latestTap() },
                        onLongPress = { lifted = true; latestHaptic() },
                        onLongPressRelease = { lifted = false; latestLongPress() },
                        onDragStart = { local ->
                            lifted = false
                            val c = coords
                            val p = latestPayload()
                            if (c != null && p != null) {
                                controller.start(p, c.positionOnScreen() + local, c.screenRect().iconCenter())
                            }
                        },
                        onDrag = { local -> coords?.let { controller.move(it.positionOnScreen() + local) } },
                        onDragEnd = { controller.end() },
                        onCancel = { lifted = false; controller.cancel() }
                    )
                }
            }
        )
}

/** Gesture used by drag sources here and inside the folder dialog. Positions are local. */
suspend fun PointerInputScope.detectTapLongPressDrag(
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onLongPressRelease: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onCancel: () -> Unit
) = awaitEachGesture {
    val down = awaitFirstDown()
    down.consume()
    val slop = viewConfiguration.touchSlop
    var outcome = 0 // 0 = long press, 1 = tap, 2 = abandoned
    val finishedEarly = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null) { outcome = 2; break }
            if (change.changedToUp()) {
                outcome = if (change.isConsumed) 2 else 1
                if (outcome == 1) change.consume()
                break
            }
            if (change.isConsumed || (change.position - down.position).getDistance() > slop) {
                outcome = 2
                break
            }
        }
    }
    if (finishedEarly != null || outcome != 0) {
        if (outcome == 1) onTap()
        return@awaitEachGesture
    }

    onLongPress()
    var dragging = false
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id }
        if (change == null) {
            if (dragging) onCancel() else onLongPressRelease()
            break
        }
        if (change.changedToUp()) {
            change.consume()
            if (dragging) onDragEnd() else onLongPressRelease()
            break
        }
        if (!dragging && (change.position - down.position).getDistance() > slop) {
            dragging = true
            onDragStart(change.position)
        }
        if (change.positionChange() != Offset.Zero) change.consume()
        if (dragging) onDrag(change.position)
    }
}

/** Draws the dragged icon, the drop ghost on the canvas and release animations. */
@Composable
fun HomeDragOverlay(
    controller: HomeDragController,
    iconSize: Dp,
    icon: @Composable (DragPayload, Dp) -> Unit,
    modifier: Modifier = Modifier
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val halfPx = with(density) { (iconSize / 2).toPx() }
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(20f)
            .onGloballyPositioned { origin = it.positionOnScreen() }
    ) {
        // Ghost outline where the icon will land on the home grid.
        val canvasTarget = controller.hoverTarget as? DropTarget.HomeCanvas
        val ghost = canvasTarget?.let { controller.tileRect(it.col, it.row) }
        if (controller.isDragging && ghost != null) {
            val center = ghost.iconCenter() - origin
            Box(
                modifier = Modifier
                    .offset { IntOffset((center.x - halfPx).roundToInt(), (center.y - halfPx).roundToInt()) }
                    .size(iconSize)
                    .border(2.dp, scheme.primary.copy(alpha = 0.7f), RoundedCornerShape(iconSize * 0.3f))
            )
        }

        controller.payload?.let { dragged ->
            val center = controller.pointer - origin
            val pickUp = remember(dragged) { Animatable(1f) }
            LaunchedEffect(dragged) { pickUp.animateTo(1.15f, tween(140)) }
            // Shrink over a folder (or an app that would become one) so the target shows through.
            val absorb by animateFloatAsState(if (controller.hoverAbsorbs) 1f else 0f, tween(140), label = "absorb")
            Box(
                modifier = Modifier
                    .offset { IntOffset((center.x - halfPx).roundToInt(), (center.y - halfPx).roundToInt()) }
                    .size(iconSize)
                    .graphicsLayer {
                        val s = pickUp.value * (1f - 0.3f * absorb)
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.2f * absorb
                        shadowElevation = 16f
                        shape = RoundedCornerShape(iconSize * 0.3f)
                        clip = false
                    }
            ) { icon(dragged, iconSize) }
        }

        controller.flights.forEach { flight ->
            androidx.compose.runtime.key(flight.id) {
                val progress = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    progress.animateTo(1f, tween(if (flight.kind == FlightKind.BACK) 260 else 220, easing = FastOutSlowInEasing))
                    controller.finishFlight(flight)
                }
                val t = progress.value
                val pos = flight.from + (flight.to - flight.from) * t - origin
                val (scale, alpha) = when (flight.kind) {
                    FlightKind.INTO_FOLDER -> (1.1f - 0.75f * t) to (1f - t)
                    FlightKind.SETTLE -> (1.15f - 0.15f * t) to (1f - 0.6f * t * t)
                    FlightKind.BACK -> (1.15f - 0.15f * t) to (1f - 0.3f * t)
                }
                Box(
                    modifier = Modifier
                        .offset { IntOffset((pos.x - halfPx).roundToInt(), (pos.y - halfPx).roundToInt()) }
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        }
                ) { icon(flight.payload, iconSize) }
            }
        }
    }
}

/** Visual feedback for a drop target that an icon is hovering over. */
fun Modifier.dropHoverHighlight(hovered: Boolean, absorbs: Boolean): Modifier = composed {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(hovered) {
        scale.animateTo(
            if (hovered && absorbs) 1.14f else if (hovered) 1.06f else 1f,
            androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 500f)
        )
    }
    val ring = MaterialTheme.colorScheme.primary
    graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .then(if (hovered) Modifier.border(2.dp, ring, RoundedCornerShape(16.dp)) else Modifier)
}
