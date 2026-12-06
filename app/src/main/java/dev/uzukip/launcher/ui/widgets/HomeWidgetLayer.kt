package dev.uzukip.launcher.ui.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.HomeWidgetItem
import kotlin.math.roundToInt

@Composable
fun HomeWidgetCanvas(
    widgets: List<HomeWidgetItem>,
    editingWidgetId: Int?,
    getOrCreateHostView: (Int, AppWidgetProviderInfo) -> PetalAppWidgetHostView?,
    onEnterEditMode: (Int) -> Unit,
    onExitEditMode: () -> Unit,
    onUpdateWidget: (HomeWidgetItem) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onConfigureWidget: (Int, AppWidgetProviderInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val cellWidthPx = canvasWidthPx / HomeWidgetItem.GRID_COLUMNS
        val cellHeightPx = canvasHeightPx / HomeWidgetItem.GRID_ROWS

        widgets.forEach { widget ->
            val providerInfo = remember(widget.appWidgetId) {
                runCatching { appWidgetManager.getAppWidgetInfo(widget.appWidgetId) }
                    .onFailure { err ->
                        CrashLogStore.log("Widgets", "getAppWidgetInfo failed for ${widget.appWidgetId}", err)
                    }
                    .getOrNull()
            }
            if (providerInfo != null) {
                val isEditing = editingWidgetId == widget.appWidgetId
                PlacedWidgetBox(
                    widget = widget,
                    providerInfo = providerInfo,
                    isEditing = isEditing,
                    cellWidthPx = cellWidthPx,
                    cellHeightPx = cellHeightPx,
                    canvasWidthPx = canvasWidthPx,
                    canvasHeightPx = canvasHeightPx,
                    getOrCreateHostView = getOrCreateHostView,
                    onLongPress = { onEnterEditMode(widget.appWidgetId) },
                    onCommitWidget = onUpdateWidget,
                    onRemove = { onRemoveWidget(widget.appWidgetId) },
                    onConfigure = if (providerInfo.configure != null) {
                        { onConfigureWidget(widget.appWidgetId, providerInfo) }
                    } else {
                        null
                    },
                    onDone = onExitEditMode
                )
            }
        }
    }
}

@Composable
private fun PlacedWidgetBox(
    widget: HomeWidgetItem,
    providerInfo: AppWidgetProviderInfo,
    isEditing: Boolean,
    cellWidthPx: Float,
    cellHeightPx: Float,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    getOrCreateHostView: (Int, AppWidgetProviderInfo) -> PetalAppWidgetHostView?,
    onLongPress: () -> Unit,
    onCommitWidget: (HomeWidgetItem) -> Unit,
    onRemove: () -> Unit,
    onConfigure: (() -> Unit)?,
    onDone: () -> Unit
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    var draft by remember(widget.appWidgetId) { mutableStateOf(widget.clamped()) }
    LaunchedEffect(widget) {
        draft = widget.clamped()
    }

    val latestDraft by rememberUpdatedState(draft)
    val latestCommit by rememberUpdatedState(onCommitWidget)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    val xPx = draft.col * cellWidthPx
    val yPx = draft.row * cellHeightPx
    val wPx = draft.colSpan * cellWidthPx
    val hPx = draft.rowSpan * cellHeightPx

    val widthDp = with(density) { wPx.toDp() }
    val heightDp = with(density) { hPx.toDp() }
    val widthDpInt = widthDp.value.roundToInt().coerceAtLeast(32)
    val heightDpInt = heightDp.value.roundToInt().coerceAtLeast(32)

    val hostView = remember(widget.appWidgetId, providerInfo) {
        getOrCreateHostView(widget.appWidgetId, providerInfo)
    } ?: return

    LaunchedEffect(hostView, widthDpInt, heightDpInt) {
        updateWidgetHostSize(hostView, widthDpInt, heightDpInt)
    }

    Box(
        modifier = Modifier
            .zIndex(if (isEditing) 3f else 1f)
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(width = widthDp, height = heightDp)
    ) {
        // Hosted Android AppWidget view
        AndroidView(
            factory = {
                (hostView.parent as? ViewGroup)?.removeView(hostView)
                hostView.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                hostView
            },
            update = { view ->
                view.editMode = isEditing
                view.onLongPress = { latestOnLongPress() }
            },
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
        )

        if (isEditing) {
            // Move gesture overlay over the widget body
            var dragAccX by remember { mutableFloatStateOf(0f) }
            var dragAccY by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scheme.primary.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .border(2.dp, scheme.primary, RoundedCornerShape(18.dp))
                    .pointerInput(widget.appWidgetId, cellWidthPx, cellHeightPx) {
                        detectDragGestures(
                            onDragStart = {
                                dragAccX = 0f
                                dragAccY = 0f
                            },
                            onDragEnd = { latestCommit(latestDraft) },
                            onDragCancel = { latestCommit(latestDraft) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccX += dragAmount.x
                                dragAccY += dragAmount.y
                                val deltaCols = (dragAccX / cellWidthPx).toInt()
                                val deltaRows = (dragAccY / cellHeightPx).toInt()
                                if (deltaCols != 0 || deltaRows != 0) {
                                    dragAccX -= deltaCols * cellWidthPx
                                    dragAccY -= deltaRows * cellHeightPx
                                    draft = draft.copy(
                                        col = (draft.col + deltaCols).coerceIn(
                                            0,
                                            HomeWidgetItem.GRID_COLUMNS - draft.colSpan
                                        ),
                                        row = (draft.row + deltaRows).coerceIn(
                                            0,
                                            HomeWidgetItem.GRID_ROWS - draft.rowSpan
                                        )
                                    )
                                }
                            }
                        )
                    }
            )

            // Left edge resize handle
            EdgeResizeHandle(
                horizontal = false,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-10).dp),
                onResizeDelta = { dx, _ ->
                    val deltaCols = (dx / cellWidthPx).toInt()
                    if (deltaCols != 0) {
                        val right = draft.col + draft.colSpan
                        val newCol = (draft.col + deltaCols).coerceIn(0, right - HomeWidgetItem.MIN_COL_SPAN)
                        val newSpan = right - newCol
                        draft = draft.copy(col = newCol, colSpan = newSpan)
                        deltaCols * cellWidthPx
                    } else 0f
                },
                onCommit = { latestCommit(latestDraft) }
            )

            // Right edge resize handle
            EdgeResizeHandle(
                horizontal = false,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 10.dp),
                onResizeDelta = { dx, _ ->
                    val deltaCols = (dx / cellWidthPx).toInt()
                    if (deltaCols != 0) {
                        val newSpan = (draft.colSpan + deltaCols).coerceIn(
                            HomeWidgetItem.MIN_COL_SPAN,
                            HomeWidgetItem.GRID_COLUMNS - draft.col
                        )
                        draft = draft.copy(colSpan = newSpan)
                        deltaCols * cellWidthPx
                    } else 0f
                },
                onCommit = { latestCommit(latestDraft) }
            )

            // Top edge resize handle
            EdgeResizeHandle(
                horizontal = true,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-10).dp),
                onResizeDelta = { _, dy ->
                    val deltaRows = (dy / cellHeightPx).toInt()
                    if (deltaRows != 0) {
                        val bottom = draft.row + draft.rowSpan
                        val newRow = (draft.row + deltaRows).coerceIn(0, bottom - HomeWidgetItem.MIN_ROW_SPAN)
                        val newSpan = bottom - newRow
                        draft = draft.copy(row = newRow, rowSpan = newSpan)
                        deltaRows * cellHeightPx
                    } else 0f
                },
                onCommit = { latestCommit(latestDraft) }
            )

            // Bottom edge resize handle
            EdgeResizeHandle(
                horizontal = true,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 10.dp),
                onResizeDelta = { _, dy ->
                    val deltaRows = (dy / cellHeightPx).toInt()
                    if (deltaRows != 0) {
                        val newSpan = (draft.rowSpan + deltaRows).coerceIn(
                            HomeWidgetItem.MIN_ROW_SPAN,
                            HomeWidgetItem.GRID_ROWS - draft.row
                        )
                        draft = draft.copy(rowSpan = newSpan)
                        deltaRows * cellHeightPx
                    } else 0f
                },
                onCommit = { latestCommit(latestDraft) }
            )
        }
    }

    // Floating widget edit toolbar positioned cleanly above (or below if near top)
    if (isEditing) {
        val showBelow = yPx < with(density) { 64.dp.toPx() }
        val toolbarY = if (showBelow) {
            (yPx + hPx + with(density) { 14.dp.toPx() })
                .coerceAtMost(canvasHeightPx - with(density) { 52.dp.toPx() })
        } else {
            (yPx - with(density) { 54.dp.toPx() }).coerceAtLeast(with(density) { 4.dp.toPx() })
        }
        val toolbarX = (xPx + wPx / 2f - with(density) { 110.dp.toPx() })
            .coerceIn(with(density) { 8.dp.toPx() }, (canvasWidthPx - with(density) { 228.dp.toPx() }).coerceAtLeast(8f))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .zIndex(4f)
                .offset { IntOffset(toolbarX.roundToInt(), toolbarY.roundToInt()) }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${draft.colSpan}×${draft.rowSpan}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                if (onConfigure != null) {
                    IconButton(
                        onClick = onConfigure,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Tune,
                            contentDescription = "Configure widget",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Remove widget",
                        tint = scheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDone,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Done editing widget",
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EdgeResizeHandle(
    horizontal: Boolean,
    modifier: Modifier = Modifier,
    onResizeDelta: (dx: Float, dy: Float) -> Float,
    onCommit: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val latestResize by rememberUpdatedState(onResizeDelta)
    val latestCommit by rememberUpdatedState(onCommit)

    Box(
        modifier = modifier
            .size(36.dp)
            .pointerInput(horizontal) {
                var accX = 0f
                var accY = 0f
                detectDragGestures(
                    onDragStart = {
                        accX = 0f
                        accY = 0f
                    },
                    onDragEnd = { latestCommit() },
                    onDragCancel = { latestCommit() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accX += dragAmount.x
                        accY += dragAmount.y
                        val consumed = latestResize(accX, accY)
                        if (consumed != 0f) {
                            if (horizontal) accY -= consumed else accX -= consumed
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (horizontal) Modifier.width(28.dp).height(8.dp)
                    else Modifier.width(8.dp).height(28.dp)
                )
                .background(scheme.primary, CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        )
    }
}

private fun updateWidgetHostSize(
    hostView: PetalAppWidgetHostView,
    widthDp: Int,
    heightDp: Int
) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(
                Bundle(),
                listOf(SizeF(widthDp.toFloat(), heightDp.toFloat()))
            )
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(Bundle(), widthDp, heightDp, widthDp, heightDp)
        }
    }
}
