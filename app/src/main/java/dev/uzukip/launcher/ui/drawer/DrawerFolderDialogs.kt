package dev.uzukip.launcher.ui.drawer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import androidx.compose.runtime.LaunchedEffect
import dev.uzukip.launcher.ui.home.detectTapLongPressDrag
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.toSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.FolderDialogStyle
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.components.SmartPickerDialog
import dev.uzukip.launcher.ui.components.SmartPickerSectionHeader
import dev.uzukip.launcher.ui.components.verticalScrollEdgeShadows
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon

/**
 * Tracks the on-screen bounds of the drawer header that is currently visible, so the
 * immersive folder dialog can place its own header exactly over it.
 */
@Stable
class FolderHeaderAnchorHolder {
    private var owner: Any? = null
    var bounds by mutableStateOf<Rect?>(null)
        private set

    fun report(owner: Any, rect: Rect, screenWidthPx: Float) {
        val onScreen = rect.left > -1f && rect.left < screenWidthPx / 2f
        if (onScreen) {
            this.owner = owner
            if (bounds != rect) bounds = rect
        } else {
            release(owner)
        }
    }

    fun release(owner: Any) {
        if (this.owner === owner) {
            this.owner = null
            bounds = null
        }
    }
}

internal fun computeFolderGridMaxHeightDp(
    appCount: Int,
    columns: Int,
    iconSizeDp: Float,
    showLabels: Boolean,
    labelLines: Int,
    labelLineHeightDp: Float,
    reverseLayout: Boolean,
    budgetMaxDp: Float
): Float {
    if (appCount <= 0 || columns <= 0 || budgetMaxDp <= 0f) return budgetMaxDp
    val tileVerticalPaddingDp = 10f
    val iconLabelGapDp = 4f
    val rowSpacingDp = 12f
    val contentEdgePaddingDp = 16f

    val labelBlockDp = if (showLabels && labelLines > 0) {
        iconLabelGapDp + labelLines * labelLineHeightDp
    } else {
        0f
    }
    val tileHeightDp = iconSizeDp + tileVerticalPaddingDp + labelBlockDp
    val totalRows = (appCount + columns - 1) / columns
    val fullContentHeightDp = contentEdgePaddingDp * 2f +
        totalRows * tileHeightDp +
        (totalRows - 1).coerceAtLeast(0) * rowSpacingDp

    if (fullContentHeightDp <= budgetMaxDp) {
        return budgetMaxDp
    }

    val rawPeekDp = if (reverseLayout) {
        // Bottom of the next row peeks in from the top edge: clear the label block + ~45% of the icon.
        5f + labelBlockDp + iconSizeDp * 0.45f
    } else {
        // Top of the next row peeks in from the bottom edge: clear top padding + ~55% of the icon.
        5f + iconSizeDp * 0.55f
    }
    val peekHeightDp = rawPeekDp.coerceAtMost(tileHeightDp * 0.8f)
    val rowStepDp = tileHeightDp + rowSpacingDp
    val fullVisibleRows = ((budgetMaxDp - contentEdgePaddingDp - peekHeightDp) / rowStepDp).toInt()
    if (fullVisibleRows < 1) {
        return budgetMaxDp
    }
    return (contentEdgePaddingDp + fullVisibleRows * rowStepDp + peekHeightDp).coerceAtMost(budgetMaxDp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderOpenDialog(
    folder: DrawerFolder,
    apps: List<AppInfo>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    initialReorderPackage: String? = null,
    onConsumeInitialReorder: () -> Unit = {},
    onDismiss: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppActions: (AppInfo) -> Unit,
    onReorderApp: (fromPackage: String, toPackage: String) -> Unit,
    onSortApps: (descending: Boolean) -> Unit,
    onRenameFolder: () -> Unit,
    onAddApps: () -> Unit,
    onDeleteFolder: () -> Unit,
    onPickColor: (() -> Unit)? = null,
    headerAnchor: Rect? = null,
    externalDrag: FolderExternalDrag? = null
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var dialogRootBounds by remember { mutableStateOf<Rect?>(null) }
    val haptics = LocalHapticFeedback.current
    // Drag state for apps dragged inside the folder and out onto the home screen.
    var panelBounds by remember { mutableStateOf<Rect?>(null) }
    // Leaving the app grid (not just the panel) hands the drag to the home screen, so the
    // folder header covering the dock does not block dropping there.
    var gridBounds by remember { mutableStateOf<Rect?>(null) }
    var draggingPackage by remember(folder.id) { mutableStateOf<String?>(null) }
    var dragTranslation by remember { mutableStateOf(Offset.Zero) }
    var detached by remember(folder.id) { mutableStateOf(false) }
    val tileBounds = remember(folder.id) { mutableMapOf<String, Rect>() }
    val badgeCounts = if (settings.showNotificationBadges) {
        NotificationBadgeStore.countsByPackage.collectAsState().value
    } else {
        emptyMap()
    }
    val isAmoledActive = settings.isDark(isSystemInDarkTheme()) && settings.amoledBlack
    val isImmersive = settings.folderDialogStyle == FolderDialogStyle.IMMERSIVE
    val bottomRightFlow = settings.bottomRightIconFlow
    val floatAtBottom = settings.stackFromBottom || bottomRightFlow
    val originalDirection = LocalLayoutDirection.current
    val gridDirection = if (bottomRightFlow) LayoutDirection.Rtl else originalDirection
    val iconSize = settings.drawerIconSizeDp.coerceIn(40, 64).dp
    val labelFontSize = settings.drawerLabelSizeSp.coerceIn(10, 16).sp
    val labelLines = if (settings.drawerTwoLineLabels) 2 else 1
    val bodyVerticalPadding = if (isImmersive) 16.dp else 12.dp
    // In immersive mode, line the folder header up with the drawer header behind it.
    val alignedAnchor = if (isImmersive) {
        headerAnchor?.takeIf { anchor ->
            val root = dialogRootBounds
            root == null || (
                anchor.left >= root.left - 1f && anchor.right <= root.right + 1f &&
                    anchor.top >= root.top - 1f && anchor.bottom <= root.bottom + 1f
                )
        }
    } else {
        null
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var isReordering by remember(folder.id) { mutableStateOf(initialReorderPackage != null) }
    var selectedMovePackage by remember(folder.id) { mutableStateOf(initialReorderPackage) }

    androidx.compose.runtime.LaunchedEffect(initialReorderPackage) {
        if (initialReorderPackage != null) {
            isReordering = true
            selectedMovePackage = initialReorderPackage
            onConsumeInitialReorder()
        }
    }

    val folderBody: @Composable (Color, Color) -> Unit = { titleColor, mutedColor ->
        val folderHeader: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (alignedAnchor != null) {
                            // Mirrors InlineCategoryHeader's paddings so title and menu line up.
                            Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp)
                        } else {
                            Modifier.padding(
                                start = 18.dp,
                                end = 8.dp,
                                top = if (floatAtBottom) 8.dp else 0.dp,
                                bottom = if (floatAtBottom) 0.dp else 8.dp
                            )
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = if (alignedAnchor != null) 2.dp else 0.dp)
                ) {
                    Text(
                        text = folder.name,
                        style = if (isImmersive) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (apps.size == 1) "1 app" else "${apps.size} apps",
                        style = MaterialTheme.typography.labelMedium,
                        color = mutedColor
                    )
                }
                Box {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Folder options",
                            tint = if (isReordering) scheme.primary else mutedColor
                        )
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add apps") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                            },
                            onClick = {
                                sortMenuExpanded = false
                                onAddApps()
                            }
                        )
                        HorizontalDivider()
                        if (apps.size > 1) {
                            DropdownMenuItem(
                                text = { Text(if (isReordering) "Done reordering" else "Reorder manually") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.OpenWith, contentDescription = null)
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    isReordering = !isReordering
                                    selectedMovePackage = null
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sort A-Z") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.SwapVert, contentDescription = null)
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    isReordering = false
                                    selectedMovePackage = null
                                    onSortApps(false)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Sort Z-A") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.SwapVert, contentDescription = null)
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    isReordering = false
                                    selectedMovePackage = null
                                    onSortApps(true)
                                }
                            )
                            HorizontalDivider()
                        }
                        DropdownMenuItem(
                            text = { Text("Rename folder") },
                            leadingIcon = {
                                Icon(Icons.Outlined.Edit, contentDescription = null)
                            },
                            onClick = {
                                sortMenuExpanded = false
                                onRenameFolder()
                            }
                        )
                        if (onPickColor != null) {
                            DropdownMenuItem(
                                text = { Text("Folder color") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Palette, contentDescription = null)
                                },
                                onClick = {
                                    sortMenuExpanded = false
                                    onPickColor()
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete folder", color = scheme.error) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Delete, contentDescription = null, tint = scheme.error)
                            },
                            onClick = {
                                sortMenuExpanded = false
                                onDeleteFolder()
                            }
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = bodyVerticalPadding)
        ) {
            if (!floatAtBottom) {
                folderHeader()
                if (!isImmersive) {
                    HorizontalDivider(
                        color = scheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            if (isReordering && apps.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (selectedMovePackage == null) {
                            "Tap an app to pick up"
                        } else {
                            "Tap destination to move"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isImmersive) Color(0xFFBFD7FF) else scheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            isReordering = false
                            selectedMovePackage = null
                        }
                    ) {
                        Text("Done")
                    }
                }
            }

            if (apps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "This folder is empty.",
                        color = mutedColor,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    TextButton(onClick = onAddApps) {
                        Text("Add apps")
                    }
                }
            } else {
                val folderGridState = rememberLazyGridState()
                val columns = if (isImmersive) settings.drawerColumns.coerceIn(4, 6) else 4
                val labelLineHeightSp = (settings.drawerLabelSizeSp.coerceIn(10, 16) + 3).sp
                val labelLineHeightDp = with(LocalDensity.current) { labelLineHeightSp.toDp().value }
                val folderMaxHeight = computeFolderGridMaxHeightDp(
                    appCount = apps.size,
                    columns = columns,
                    iconSizeDp = iconSize.value,
                    showLabels = settings.showDrawerLabels,
                    labelLines = labelLines,
                    labelLineHeightDp = labelLineHeightDp,
                    reverseLayout = bottomRightFlow,
                    budgetMaxDp = if (isImmersive) 540f else 360f
                ).dp
                CompositionLocalProvider(LocalLayoutDirection provides gridDirection) {
                    LazyVerticalGrid(
                        state = folderGridState,
                        columns = GridCells.Fixed(columns),
                        reverseLayout = bottomRightFlow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = folderMaxHeight)
                            .onGloballyPositioned { gridBounds = Rect(it.positionOnScreen(), it.size.toSize()) }
                            .verticalScrollEdgeShadows(
                                state = folderGridState,
                                reverseLayout = bottomRightFlow
                            ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = if (floatAtBottom) {
                            Arrangement.spacedBy(12.dp, Alignment.Bottom)
                        } else {
                            Arrangement.spacedBy(12.dp, Alignment.Top)
                        }
                    ) {
                        items(apps, key = { it.componentKey }) { app ->
                            CompositionLocalProvider(LocalLayoutDirection provides originalDirection) {
                                val isSelected = isReordering && selectedMovePackage == app.packageName
                                val tileShape = RoundedCornerShape(12.dp)
                                val highlightModifier = when {
                                    isSelected -> Modifier
                                        .background(scheme.primaryContainer.copy(alpha = 0.7f), tileShape)
                                        .border(BorderStroke(1.5.dp, scheme.primary), tileShape)
                                    isReordering -> Modifier
                                        .background(scheme.surfaceContainerHighest.copy(alpha = 0.35f), tileShape)
                                    else -> Modifier
                                }
                                val appBadge = if (settings.showNotificationBadges) {
                                    badgeCounts[app.packageName] ?: 0
                                } else {
                                    0
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(tileShape)
                                        .then(highlightModifier)
                                        .then(
                                            if (externalDrag != null && !isReordering) {
                                                Modifier
                                                    .onGloballyPositioned { tileBounds[app.packageName] = Rect(it.positionOnScreen(), it.size.toSize()) }
                                                    .pointerInput(app.packageName) {
                                                        var tileOrigin = Offset.Zero
                                                        var startLocal = Offset.Zero
                                                        detectTapLongPressDrag(
                                                            onTap = {
                                                                onDismiss()
                                                                onLaunchApp(app)
                                                            },
                                                            onLongPress = {
                                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            },
                                                            onLongPressRelease = { onAppActions(app) },
                                                            onDragStart = { local ->
                                                                tileOrigin = tileBounds[app.packageName]?.topLeft ?: Offset.Zero
                                                                startLocal = local
                                                                dragTranslation = Offset.Zero
                                                                draggingPackage = app.packageName
                                                            },
                                                            onDrag = { local ->
                                                                val screen = tileOrigin + local
                                                                if (!detached) {
                                                                    dragTranslation = local - startLocal
                                                                    val panel = gridBounds ?: panelBounds
                                                                    if (panel != null && !panel.contains(screen)) {
                                                                        detached = true
                                                                        val tile = tileBounds[app.packageName]
                                                                        val iconCenter = tile?.let {
                                                                            Offset(it.center.x, it.top + 5.dp.toPx() + iconSize.toPx() / 2)
                                                                        }?.plus(dragTranslation)
                                                                        externalDrag.onDragOutStart(app, screen, iconCenter)
                                                                    }
                                                                } else {
                                                                    externalDrag.onDragOutMove(screen)
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                if (detached) {
                                                                    externalDrag.onDragOutEnd()
                                                                } else {
                                                                    val pointer = tileOrigin + startLocal + dragTranslation
                                                                    tileBounds.entries
                                                                        .firstOrNull { (pkg, rect) -> pkg != app.packageName && rect.contains(pointer) }
                                                                        ?.let { (pkg, _) -> onReorderApp(app.packageName, pkg) }
                                                                }
                                                                draggingPackage = null
                                                                dragTranslation = Offset.Zero
                                                            },
                                                            onCancel = {
                                                                if (detached) externalDrag.onDragOutCancel()
                                                                draggingPackage = null
                                                                dragTranslation = Offset.Zero
                                                            }
                                                        )
                                                    }
                                                    .then(
                                                        if (draggingPackage == app.packageName) {
                                                            Modifier
                                                                .zIndex(5f)
                                                                .graphicsLayer {
                                                                    translationX = dragTranslation.x
                                                                    translationY = dragTranslation.y
                                                                    scaleX = 1.1f
                                                                    scaleY = 1.1f
                                                                }
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
                                            } else {
                                                Modifier.combinedClickable(
                                            role = Role.Button,
                                            onClick = {
                                                if (isReordering) {
                                                    val current = selectedMovePackage
                                                    when {
                                                        current == null -> selectedMovePackage = app.packageName
                                                        current == app.packageName -> selectedMovePackage = null
                                                        else -> {
                                                            onReorderApp(current, app.packageName)
                                                            selectedMovePackage = null
                                                        }
                                                    }
                                                } else {
                                                    onDismiss()
                                                    onLaunchApp(app)
                                                }
                                            },
                                            onLongClick = {
                                                if (!isReordering) onAppActions(app)
                                            }
                                        )
                                            }
                                        )
                                        .padding(horizontal = 4.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AdaptiveAppIcon(
                                        app = app,
                                        appRepository = appRepository,
                                        appearance = settings.iconAppearance,
                                        size = iconSize,
                                        badgeCount = appBadge,
                                        showBadgeCount = settings.showNotificationCount,
                                        modifier = Modifier.clearAndSetSemantics {}
                                    )
                                    if (settings.showDrawerLabels) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = labelFontSize,
                                                lineHeight = (settings.drawerLabelSizeSp.coerceIn(10, 16) + 3).sp
                                            ),
                                            color = titleColor,
                                            minLines = labelLines,
                                            maxLines = labelLines,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (floatAtBottom) {
                if (!isImmersive) {
                    HorizontalDivider(
                        color = scheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                folderHeader()
            }
        }
    }

    val dialogAlignment = if (floatAtBottom) Alignment.BottomCenter else Alignment.Center
    if (isImmersive) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            DialogDimWhenDetached(detached)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (detached) 0f else 1f }
                    .background(if (isAmoledActive) Color(0xF2000000) else Color(0xD90B0E17))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .onGloballyPositioned { coordinates ->
                        val bounds = Rect(coordinates.positionOnScreen(), coordinates.size.toSize())
                        if (dialogRootBounds != bounds) dialogRootBounds = bounds
                    }
                    .then(
                        immersiveDialogPadding(
                            anchor = alignedAnchor,
                            root = dialogRootBounds,
                            floatAtBottom = floatAtBottom,
                            bodyVerticalPadding = bodyVerticalPadding,
                            density = density
                        )
                    ),
                contentAlignment = dialogAlignment
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { panelBounds = Rect(it.positionOnScreen(), it.size.toSize()) }
                        // Hide the first frame while the dialog root is measured, so the
                        // anchored header does not jump into place.
                        .graphicsLayer { alpha = if (alignedAnchor != null && dialogRootBounds == null) 0f else 1f }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    folderBody(Color.White, Color(0xFFB7C0D6))
                }
            }
        }
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            DialogDimWhenDetached(detached)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (detached) 0f else 1f }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .safeDrawingPadding()
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = 20.dp,
                        bottom = if (floatAtBottom) 24.dp else 20.dp
                    ),
                contentAlignment = dialogAlignment
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { panelBounds = Rect(it.positionOnScreen(), it.size.toSize()) }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    folderBody(scheme.onSurface, scheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Lets an app be dragged out of an open folder onto the home screen. Positions are in screen
 * coordinates; once the drag leaves the folder panel the dialog turns invisible but keeps
 * receiving the touch, and forwards it here.
 */
interface FolderExternalDrag {
    fun onDragOutStart(app: AppInfo, screenPointer: Offset, iconCenter: Offset?)
    fun onDragOutMove(screenPointer: Offset)
    fun onDragOutEnd()
    fun onDragOutCancel()
}

@Composable
private fun DialogDimWhenDetached(detached: Boolean) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    LaunchedEffect(detached, window) {
        if (detached) window?.setDimAmount(0f)
    }
}

@Composable
private fun immersiveDialogPadding(
    anchor: Rect?,
    root: Rect?,
    floatAtBottom: Boolean,
    bodyVerticalPadding: androidx.compose.ui.unit.Dp,
    density: androidx.compose.ui.unit.Density
): Modifier {
    if (anchor == null || root == null) {
        return Modifier
            .safeDrawingPadding()
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = 20.dp,
                bottom = if (floatAtBottom) 28.dp else 20.dp
            )
    }
    return with(density) {
        val start = (anchor.left - root.left).coerceAtLeast(0f).toDp()
        val end = (root.right - anchor.right).coerceAtLeast(0f).toDp()
        if (floatAtBottom) {
            val bottom = (root.bottom - anchor.bottom).toDp() - bodyVerticalPadding
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .padding(start = start, end = end, top = 20.dp, bottom = bottom.coerceAtLeast(0.dp))
        } else {
            val top = (anchor.top - root.top).toDp() - bodyVerticalPadding
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(start = start, end = end, top = top.coerceAtLeast(0.dp), bottom = 20.dp)
        }
    }
}

@Composable
fun FolderActionsDialog(
    folder: DrawerFolder,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onAddApps: () -> Unit,
    onMoveIcon: () -> Unit,
    onDelete: () -> Unit,
    onPickColor: (() -> Unit)? = null,
    moveLabel: String = "Move folder",
    moveIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.OpenWith,
    subtitle: String = "Folder"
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
                        .padding(start = 18.dp, top = 6.dp, end = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(scheme.primaryContainer, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(
                    color = scheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(4.dp))
                FolderActionRow(Icons.Outlined.Add, "Add apps") {
                    onDismiss()
                    onAddApps()
                }
                FolderActionRow(Icons.Outlined.Edit, "Rename folder") {
                    onDismiss()
                    onRename()
                }
                if (onPickColor != null) {
                    FolderActionRow(Icons.Outlined.Palette, "Folder color") {
                        onDismiss()
                        onPickColor()
                    }
                }
                FolderActionRow(moveIcon, moveLabel) {
                    onDismiss()
                    onMoveIcon()
                }
                FolderActionRow(Icons.Outlined.Delete, "Delete folder", destructive = true) {
                    onDismiss()
                    onDelete()
                }
            }
        }
    }
}

@Composable
private fun FolderActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val tint = if (destructive) scheme.error else scheme.onSurfaceVariant
    val textColor = if (destructive) scheme.error else scheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = textColor)
    }
}

@Composable
fun FolderNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Folder name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim().ifBlank { "Folder" }) },
                enabled = name.isNotBlank()
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PickFolderForAppDialog(
    app: AppInfo,
    folders: List<DrawerFolder>,
    onDismiss: () -> Unit,
    onPickFolder: (DrawerFolder) -> Unit,
    onCreateNewFolder: () -> Unit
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
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "Add ${app.label} to folder",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )
                HorizontalDivider(
                    color = scheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(4.dp))
                folders.forEach { folder ->
                    FolderActionRow(Icons.Outlined.Folder, folder.name) {
                        onDismiss()
                        onPickFolder(folder)
                    }
                }
                FolderActionRow(Icons.Outlined.CreateNewFolder, "New folder...") {
                    onDismiss()
                    onCreateNewFolder()
                }
            }
        }
    }
}

@Composable
fun AddAppsToFolderDialog(
    folder: DrawerFolder,
    candidateApps: List<AppInfo>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onToggleApp: (packageName: String, currentlyInFolder: Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val inFolder = remember(folder.packageNames) { folder.packageNames.toSet() }
    var query by remember { mutableStateOf("") }
    val filtered = remember(candidateApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) candidateApps else candidateApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    SmartPickerDialog(
        title = "Apps in ${folder.name}",
        query = query,
        onQueryChange = { query = it },
        onDismiss = onDismiss,
        searchPlaceholder = "Search apps",
        trailingHeaderAction = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    ) {
        if (filtered.isEmpty()) {
            item {
                Text(
                    text = "No matching apps.",
                    color = scheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                )
            }
        } else {
            item { SmartPickerSectionHeader("Apps") }
            items(filtered, key = { it.componentKey }) { app ->
                val checked = app.packageName in inFolder
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Checkbox) {
                            onToggleApp(app.packageName, checked)
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AdaptiveAppIcon(
                        app = app,
                        appRepository = appRepository,
                        appearance = settings.iconAppearance,
                        size = 40.dp,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleApp(app.packageName, checked) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderColorPickerDialog(
    folderName: String,
    currentColor: Long?,
    onDismiss: () -> Unit,
    onSelectColor: (Long?) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val swatches = remember {
        listOf(
            0xFF1C2338L, 0xFF3B82F6L, 0xFF5B6CE1L, 0xFF8B5CF6L,
            0xFF2E7D6FL, 0xFF16A34AL, 0xFFD96B43L, 0xFFB4536CL,
            0xFFEAB308L, 0xFFF2F4F8L
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Folder color") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Choose a custom icon background for \"$folderName\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    swatches.forEach { argb ->
                        val selected = currentColor == argb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(argb.toInt()))
                                .then(
                                    if (selected) Modifier.border(2.5.dp, scheme.primary, CircleShape)
                                    else Modifier.border(1.dp, scheme.outlineVariant, CircleShape)
                                )
                                .clickable(role = Role.Button) {
                                    onSelectColor(argb)
                                    onDismiss()
                                }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        dismissButton = {
            if (currentColor != null) {
                TextButton(
                    onClick = {
                        onSelectColor(null)
                        onDismiss()
                    }
                ) { Text("Use default") }
            }
        }
    )
}

@Composable
fun CustomSortProtectionDialog(
    categoryLabel: String,
    onDismiss: () -> Unit,
    onConfirmCustomOrder: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Switch to custom order?") },
        text = {
            Text(
                "$categoryLabel is currently sorted automatically (A-Z). Moving icons will switch this category to manual order and ignore automatic sorting. You can restore automatic sorting anytime from the category menu."
            )
        },
        confirmButton = {
            Button(onClick = onConfirmCustomOrder) {
                Text("Use custom order")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CustomSortProtectionDialog(
    category: AppCategory,
    onDismiss: () -> Unit,
    onConfirmCustomOrder: () -> Unit
) {
    CustomSortProtectionDialog(
        categoryLabel = category.label,
        onDismiss = onDismiss,
        onConfirmCustomOrder = onConfirmCustomOrder
    )
}
