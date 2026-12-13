package dev.uzukip.launcher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.DragSource
import dev.uzukip.launcher.model.DropTarget
import dev.uzukip.launcher.model.FolderBackgroundMode
import dev.uzukip.launcher.model.HomeFolderItem
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import kotlin.math.roundToInt

@Composable
fun HomeFolderLayer(
    folders: List<HomeFolderItem>,
    resolveApp: (String?) -> AppInfo?,
    hiddenPackages: Set<String>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    movingFolderId: String?,
    onOpenFolder: (HomeFolderItem) -> Unit,
    onLongPressFolder: (HomeFolderItem) -> Unit,
    onUpdateFolder: (HomeFolderItem) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onExitMoveMode: () -> Unit,
    modifier: Modifier = Modifier,
    dragController: HomeDragController? = null,
    onHaptic: () -> Unit = {}
) {
    if (folders.isEmpty()) return
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val badgeCounts = if (settings.showNotificationBadges) {
            NotificationBadgeStore.countsByPackage.collectAsState().value
        } else {
            emptyMap()
        }
        val density = LocalDensity.current
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val cellWidthPx = canvasWidthPx / HomeWidgetItem.GRID_COLUMNS
        val cellHeightPx = canvasHeightPx / HomeWidgetItem.GRID_ROWS

        folders.forEach { folder ->
            val apps = remember(folder.packageNames, hiddenPackages, resolveApp) {
                folder.packageNames
                    .filterNot { it in hiddenPackages }
                    .mapNotNull { resolveApp(it) }
            }
            val badgeCount = if (settings.showNotificationBadges) {
                apps.sumOf { badgeCounts[it.packageName] ?: 0 }
            } else {
                0
            }
            PlacedHomeFolder(
                folder = folder,
                apps = apps,
                appRepository = appRepository,
                settings = settings,
                badgeCount = badgeCount,
                isMoving = movingFolderId == folder.id,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                onClick = { onOpenFolder(folder) },
                onLongPress = { onLongPressFolder(folder) },
                onCommit = onUpdateFolder,
                onRemove = { onRemoveFolder(folder.id) },
                onDone = onExitMoveMode,
                dragController = dragController,
                onHaptic = onHaptic
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlacedHomeFolder(
    folder: HomeFolderItem,
    apps: List<AppInfo>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    badgeCount: Int,
    isMoving: Boolean,
    cellWidthPx: Float,
    cellHeightPx: Float,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onCommit: (HomeFolderItem) -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit,
    dragController: HomeDragController? = null,
    onHaptic: () -> Unit = {}
) {
    val dragKey = homeFolderDragKey(folder.id)
    val hovered = dragController?.hoverKey == dragKey
    val hidden = dragController?.isHidden(dragKey) == true
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    var draft by remember(folder.id) { mutableStateOf(folder.clamped()) }
    LaunchedEffect(folder) { draft = folder.clamped() }

    val latestDraft by rememberUpdatedState(draft)
    val latestCommit by rememberUpdatedState(onCommit)

    val xPx = draft.col * cellWidthPx
    val yPx = draft.row * cellHeightPx
    val wPx = HomeShortcutItem.COL_SPAN * cellWidthPx
    val hPx = HomeShortcutItem.ROW_SPAN * cellHeightPx
    val widthDp = with(density) { wPx.toDp() }.coerceAtLeast(64.dp)
    val heightDp = with(density) { hPx.toDp() }.coerceAtLeast(78.dp)


    Box(
        modifier = Modifier
            .zIndex(if (isMoving) 5f else 2f)
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(width = widthDp, height = heightDp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (isMoving) {
                        Modifier
                            .background(scheme.primary.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                            .border(2.dp, scheme.primary, RoundedCornerShape(12.dp))
                            .pointerInput(folder.id, cellWidthPx, cellHeightPx) {
                                var accX = 0f
                                var accY = 0f
                                detectDragGestures(
                                    onDragStart = { accX = 0f; accY = 0f },
                                    onDragEnd = { latestCommit(latestDraft) },
                                    onDragCancel = { latestCommit(latestDraft) },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        accX += dragAmount.x
                                        accY += dragAmount.y
                                        val dCol = (accX / cellWidthPx).toInt()
                                        val dRow = (accY / cellHeightPx).toInt()
                                        if (dCol != 0 || dRow != 0) {
                                            accX -= dCol * cellWidthPx
                                            accY -= dRow * cellHeightPx
                                            draft = draft.copy(
                                                col = (draft.col + dCol).coerceIn(
                                                    0,
                                                    HomeWidgetItem.GRID_COLUMNS - HomeShortcutItem.COL_SPAN
                                                ),
                                                row = (draft.row + dRow).coerceIn(
                                                    0,
                                                    HomeWidgetItem.GRID_ROWS - HomeShortcutItem.ROW_SPAN
                                                )
                                            )
                                        }
                                    }
                                )
                            }
                    } else if (dragController != null) {
                        Modifier.homeDragSource(
                            controller = dragController,
                            payload = {
                                DragPayload(
                                    source = DragSource.HomeFolder(folder.id),
                                    isFolder = true,
                                    sourceKey = dragKey,
                                    folderId = folder.id
                                )
                            },
                            onTap = onClick,
                            onLongPress = onLongPress,
                            onLongPressHaptic = onHaptic
                        )
                    } else {
                        Modifier.combinedClickable(
                            role = Role.Button,
                            onClick = onClick,
                            onLongClick = onLongPress,
                            onLongClickLabel = "Manage home folder"
                        )
                    }
                )
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .semantics { contentDescription = folder.name },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            HomeFolderIcon(
                folder = folder,
                apps = apps,
                appRepository = appRepository,
                settings = settings,
                size = 48.dp,
                badgeCount = badgeCount,
                modifier = Modifier
                    .graphicsLayer { alpha = if (hidden) 0f else 1f }
                    .then(
                        if (dragController != null) {
                            Modifier
                                .homeDropTarget(dragController, dragKey, DropTarget.HomeFolder(folder.id))
                                .dropHoverHighlight(hovered = hovered, absorbs = true)
                        } else {
                            Modifier
                        }
                    )
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(Color.Black, Offset(0f, 1f), blurRadius = 3f)
                ),
                color = GlassColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = if (hidden) 0f else 1f }.clearAndSetSemantics {}
            )
        }
    }

    if (isMoving) {
        val showBelow = yPx < with(density) { 56.dp.toPx() }
        val toolbarY = if (showBelow) {
            (yPx + hPx + with(density) { 8.dp.toPx() }).coerceAtMost(canvasHeightPx - with(density) { 48.dp.toPx() })
        } else {
            (yPx - with(density) { 46.dp.toPx() }).coerceAtLeast(with(density) { 4.dp.toPx() })
        }
        val toolbarX = (xPx + wPx / 2f - with(density) { 64.dp.toPx() })
            .coerceIn(with(density) { 8.dp.toPx() }, (canvasWidthPx - with(density) { 136.dp.toPx() }).coerceAtLeast(8f))

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .zIndex(6f)
                .offset { IntOffset(toolbarX.roundToInt(), toolbarY.roundToInt()) }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onRemove, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Remove folder", tint = scheme.error, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDone, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done moving folder", tint = scheme.primary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Folder tile with a 2x2 app preview, shared by home canvas folders and dock folders. */
@Composable
fun HomeFolderIcon(
    folder: HomeFolderItem,
    apps: List<AppInfo>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    size: Dp,
    badgeCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = settings.isDark(isSystemInDarkTheme())
    val folderBg = when {
        folder.customColor != null -> Color(folder.customColor.toInt()).copy(alpha = 0.88f)
        settings.folderBackgroundMode == FolderBackgroundMode.LIGHT -> Color(0xD8F1F4FA)
        settings.folderBackgroundMode == FolderBackgroundMode.DARK -> Color(0xCC121622)
        isDark -> Color(0xA61A2033)
        else -> Color(0xCCF1F4FA)
    }
    val emptyIconTint = if (folderBg.luminance() > 0.55f) Color(0xFF1A2033) else Color.White
    val padding = size * (5f / 48f)
    val gap = 2.dp
    val cellSize = (size - padding * 2 - gap) / 2
    val corner = RoundedCornerShape(size * (15f / 48f))

    Box(
        modifier = modifier
            .size(size)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(corner)
                .background(folderBg)
                .border(1.dp, Color.White.copy(alpha = 0.24f), corner)
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            val previewApps = apps.take(4)
            if (previewApps.isEmpty()) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = null,
                    tint = emptyIconTint.copy(alpha = 0.85f),
                    modifier = Modifier.size(size * 0.46f)
                )
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(gap),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (r in 0 until 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            for (c in 0 until 2) {
                                val app = previewApps.getOrNull(r * 2 + c)
                                if (app != null) {
                                    AdaptiveAppIcon(
                                        app = app,
                                        appRepository = appRepository,
                                        appearance = settings.iconAppearance,
                                        size = cellSize
                                    )
                                } else {
                                    Spacer(Modifier.size(cellSize))
                                }
                            }
                        }
                    }
                }
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(scheme.error)
                    .border(1.5.dp, scheme.surface, CircleShape)
            )
        }
    }
}

fun homeFolderDragKey(folderId: String) = "home-folder:$folderId"
