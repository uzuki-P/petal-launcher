package dev.uzukip.launcher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.components.verticalScrollEdgeShadows
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeShortcutLayer(
    shortcuts: List<HomeShortcutItem>,
    resolveApp: (String?) -> AppInfo?,
    appRepository: AppRepository,
    settings: LauncherSettings,
    movingShortcutId: String?,
    onLaunchShortcut: (HomeShortcutItem) -> Unit,
    onLongPressShortcut: (HomeShortcutItem) -> Unit,
    onUpdateShortcut: (HomeShortcutItem) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onExitMoveMode: () -> Unit,
    modifier: Modifier = Modifier
) {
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

        shortcuts.forEach { item ->
            val app = resolveApp(item.packageName)
            val isMoving = movingShortcutId == item.id
            val badgeCount = if (settings.showNotificationBadges) badgeCounts[item.packageName] ?: 0 else 0
            PlacedHomeShortcut(
                item = item,
                app = app,
                appRepository = appRepository,
                settings = settings,
                badgeCount = badgeCount,
                isMoving = isMoving,
                cellWidthPx = cellWidthPx,
                cellHeightPx = cellHeightPx,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                onClick = { onLaunchShortcut(item) },
                onLongPress = { onLongPressShortcut(item) },
                onCommit = onUpdateShortcut,
                onRemove = { onRemoveShortcut(item.id) },
                onDone = onExitMoveMode
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlacedHomeShortcut(
    item: HomeShortcutItem,
    app: AppInfo?,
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
    onCommit: (HomeShortcutItem) -> Unit,
    onRemove: () -> Unit,
    onDone: () -> Unit
) {
    val density = LocalDensity.current
    val scheme = MaterialTheme.colorScheme
    var draft by remember(item.id) { mutableStateOf(item.clamped()) }
    LaunchedEffect(item) {
        draft = item.clamped()
    }
    val latestDraft by rememberUpdatedState(draft)
    val latestCommit by rememberUpdatedState(onCommit)

    val xPx = draft.col * cellWidthPx
    val yPx = draft.row * cellHeightPx
    val wPx = HomeShortcutItem.COL_SPAN * cellWidthPx
    val hPx = HomeShortcutItem.ROW_SPAN * cellHeightPx
    val widthDp = with(density) { wPx.toDp() }
    val heightDp = with(density) { hPx.toDp() }

    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi
    val shortcutBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        item.packageName,
        item.shortcutId
    ) {
        value = if (item.shortcutId != null) {
            withContext(Dispatchers.IO) {
                appRepository.findShortcut(item.packageName, item.shortcutId)
                    ?.let { appRepository.loadShortcutIcon(it.shortcutInfo, densityDpi) }
                    ?.let { runCatching { it.toBitmap(width = 128, height = 128).asImageBitmap() }.getOrNull() }
            }
        } else {
            null
        }
    }

    var dragAccX by remember { mutableFloatStateOf(0f) }
    var dragAccY by remember { mutableFloatStateOf(0f) }

    val moveModifier = if (isMoving) {
        Modifier
            .background(scheme.primary.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
            .border(2.dp, scheme.primary, RoundedCornerShape(18.dp))
            .pointerInput(item.id, cellWidthPx, cellHeightPx) {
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
                        val dCol = (dragAccX / cellWidthPx).toInt()
                        val dRow = (dragAccY / cellHeightPx).toInt()
                        if (dCol != 0 || dRow != 0) {
                            dragAccX -= dCol * cellWidthPx
                            dragAccY -= dRow * cellHeightPx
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
    } else {
        Modifier.combinedClickable(
            role = Role.Button,
            onClick = onClick,
            onLongClick = onLongPress,
            onLongClickLabel = "Shortcut options"
        )
    }

    Box(
        modifier = Modifier
            .zIndex(if (isMoving) 3f else 2f)
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(width = widthDp, height = heightDp)
            .clip(RoundedCornerShape(12.dp))
            .then(moveModifier)
            .semantics { contentDescription = item.label },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (item.shortcutId == null && app != null) {
                AdaptiveAppIcon(
                    app = app,
                    appRepository = appRepository,
                    appearance = settings.iconAppearance,
                    size = 50.dp,
                    badgeCount = badgeCount,
                    showBadgeCount = settings.showNotificationCount
                )
            } else {
                Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHighest)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (shortcutBitmap != null) {
                            Image(
                                bitmap = shortcutBitmap!!,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Shortcut,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (app != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(20.dp)
                                .background(scheme.surface, CircleShape)
                                .padding(1.dp)
                        ) {
                            AdaptiveAppIcon(
                                app = app,
                                appRepository = appRepository,
                                appearance = settings.iconAppearance,
                                size = 18.dp
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(Color.Black, Offset(0f, 1f), blurRadius = 3f)
                ),
                color = GlassColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }

    if (isMoving) {
        val showBelow = yPx < with(density) { 58.dp.toPx() }
        val toolbarY = if (showBelow) {
            (yPx + hPx + with(density) { 8.dp.toPx() })
                .coerceAtMost(canvasHeightPx - with(density) { 48.dp.toPx() })
        } else {
            (yPx - with(density) { 48.dp.toPx() }).coerceAtLeast(with(density) { 4.dp.toPx() })
        }
        val toolbarX = (xPx + wPx / 2f - with(density) { 56.dp.toPx() })
            .coerceIn(with(density) { 8.dp.toPx() }, (canvasWidthPx - with(density) { 120.dp.toPx() }).coerceAtLeast(8f))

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
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Remove from home",
                        tint = scheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDone, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = "Done moving shortcut",
                        tint = scheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PinnedShortcutActionDialog(
    item: HomeShortcutItem,
    app: AppInfo?,
    onDismiss: () -> Unit,
    onMove: () -> Unit,
    onRemove: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = scheme.surfaceContainerHigh,
            contentColor = scheme.onSurface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, top = 6.dp, end = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app?.label ?: "Shortcut",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            onDismiss()
                            onOpenAppInfo()
                        }
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = "App info",
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(
                    color = scheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable(role = Role.Button) {
                            onDismiss()
                            onMove()
                        }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.OpenWith,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = scheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(14.dp))
                    Text("Move shortcut", style = MaterialTheme.typography.bodyLarge)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clickable(role = Role.Button) {
                            onDismiss()
                            onRemove()
                        }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = scheme.error
                    )
                    Spacer(Modifier.width(14.dp))
                    Text("Remove from home", style = MaterialTheme.typography.bodyLarge, color = scheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShortcutPickerSheet(
    visibleApps: List<AppInfo>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onPickApp: (AppInfo) -> Unit,
    onPickShortcut: (AppShortcutItem) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Apps, 1 = App Shortcuts
    var query by remember { mutableStateOf("") }

    val allShortcuts by produceState<List<Pair<AppInfo, AppShortcutItem>>>(
        initialValue = emptyList(),
        visibleApps
    ) {
        value = appRepository.loadAllShortcuts(visibleApps)
    }

    val filteredApps = remember(visibleApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) visibleApps
        else visibleApps.filter { it.label.lowercase().contains(q) }
    }
    val filteredShortcuts = remember(allShortcuts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allShortcuts
        else allShortcuts.filter { (app, sc) ->
            sc.label.lowercase().contains(q) || app.label.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add Shortcut",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("Apps", "App Shortcuts")
                tabs.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = tabIndex == index,
                        onClick = { tabIndex = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        label = { Text(label) }
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (tabIndex == 0) "Search apps" else "Search shortcuts") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            )

            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScrollEdgeShadows(listState),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (tabIndex == 0) {
                    items(filteredApps, key = { it.componentKey }) { app ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = scheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(role = Role.Button) {
                                    onDismiss()
                                    onPickApp(app)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AdaptiveAppIcon(
                                    app = app,
                                    appRepository = appRepository,
                                    appearance = settings.iconAppearance,
                                    size = 40.dp,
                                    modifier = Modifier.clearAndSetSemantics {}
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.category.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (filteredShortcuts.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No app shortcuts available. Set Petal Launcher as default launcher to access app shortcuts.",
                                    color = scheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    } else {
                        items(
                            items = filteredShortcuts,
                            key = { "${it.second.packageName}/${it.second.id}" }
                        ) { (app, shortcut) ->
                            ShortcutPickerRow(
                                app = app,
                                shortcut = shortcut,
                                appRepository = appRepository,
                                onClick = {
                                    onDismiss()
                                    onPickShortcut(shortcut)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutPickerRow(
    app: AppInfo,
    shortcut: AppShortcutItem,
    appRepository: AppRepository,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi
    val bitmap by produceState<ImageBitmap?>(initialValue = null, shortcut.packageName, shortcut.id) {
        value = withContext(Dispatchers.IO) {
            appRepository.loadShortcutIcon(shortcut.shortcutInfo, densityDpi)
                ?.let { runCatching { it.toBitmap(width = 96, height = 96).asImageBitmap() }.getOrNull() }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(scheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = null,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Shortcut,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
