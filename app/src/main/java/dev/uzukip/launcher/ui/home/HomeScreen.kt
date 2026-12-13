package dev.uzukip.launcher.ui.home

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import dev.uzukip.launcher.model.DragSource
import dev.uzukip.launcher.model.DropTarget
import dev.uzukip.launcher.ui.drawer.FolderExternalDrag
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.CustomIconOverride
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.HomeFolderItem
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SettingsRoute
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.components.AppActionDialog
import dev.uzukip.launcher.ui.components.SmartPickerDialog
import dev.uzukip.launcher.ui.components.SmartPickerSectionHeader
import dev.uzukip.launcher.ui.components.verticalScrollEdgeShadows
import dev.uzukip.launcher.ui.drawer.AddAppsToFolderDialog
import dev.uzukip.launcher.ui.drawer.DrawerDragMath
import dev.uzukip.launcher.ui.drawer.FolderActionsDialog
import dev.uzukip.launcher.ui.drawer.FolderColorPickerDialog
import dev.uzukip.launcher.ui.drawer.FolderNameDialog
import dev.uzukip.launcher.ui.drawer.FolderOpenDialog
import dev.uzukip.launcher.ui.drawer.PickFolderForAppDialog
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import dev.uzukip.launcher.ui.theme.launcherSurface
import dev.uzukip.launcher.ui.widgets.HomeWidgetCanvas
import dev.uzukip.launcher.ui.widgets.PetalAppWidgetHostView
import dev.uzukip.launcher.ui.widgets.WidgetPickerSheet
import kotlin.math.abs

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    editingWidgetId: Int?,
    getOrCreateHostView: (Int, AppWidgetProviderInfo) -> PetalAppWidgetHostView?,
    onEnterWidgetEditMode: (Int) -> Unit,
    onExitWidgetEditMode: () -> Unit,
    onPickWidget: (AppWidgetProviderInfo) -> Unit,
    onUpdateWidget: (HomeWidgetItem) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onConfigureWidget: (Int, AppWidgetProviderInfo) -> Unit,
    onAddAppToHome: (AppInfo) -> Unit,
    onAddShortcutToHome: (AppShortcutItem) -> Unit,
    onLaunchHomeShortcut: (HomeShortcutItem) -> Unit,
    onUpdateHomeShortcut: (HomeShortcutItem) -> Unit,
    onRemoveHomeShortcut: (String) -> Unit,
    onCreateHomeFolder: (name: String, initialPackages: List<String>, customColor: Long?) -> Unit = { _, _, _ -> },
    onUpdateHomeFolder: (HomeFolderItem) -> Unit = {},
    onRenameHomeFolder: (folderId: String, newName: String) -> Unit = { _, _ -> },
    onSetHomeFolderColor: (folderId: String, colorArgb: Long?) -> Unit = { _, _ -> },
    onDeleteHomeFolder: (folderId: String) -> Unit = {},
    onAddAppToHomeFolder: (folderId: String, packageName: String) -> Unit = { _, _ -> },
    onRemoveAppFromHomeFolder: (folderId: String, packageName: String) -> Unit = { _, _ -> },
    onReorderHomeFolderApp: (folderId: String, fromPackage: String, toPackage: String) -> Unit = { _, _, _ -> },
    onSortHomeFolderApps: (folderId: String, descending: Boolean) -> Unit = { _, _ -> },
    onMoveHomeShortcutIntoFolder: (shortcutItemId: String, folderId: String) -> Unit = { _, _ -> },
    onCreateHomeFolderFromShortcut: (shortcutItemId: String, name: String) -> Unit = { _, _ -> },
    onCreateDockFolder: (pageIndex: Int, slotIndex: Int, name: String, initialPackages: List<String>) -> Unit =
        { _, _, _, _ -> },
    onMoveDockAppIntoFolder: (pageIndex: Int, slotIndex: Int, folderId: String) -> Unit = { _, _, _ -> },
    onMoveDockFolderToHome: (folderId: String) -> Unit = {},
    onMoveHomeFolderToDock: (folderId: String) -> Unit = {},
    onApplyHomeDrop: (source: DragSource, target: DropTarget) -> Unit = { _, _ -> },
    /** Shared with the drawer; when given, the caller draws the drag overlay above both. */
    externalDragController: HomeDragController? = null,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSettingsRoute: (SettingsRoute) -> Unit = { onOpenSettings() },
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onMoveCategory: (packageName: String, category: AppCategory) -> Unit,
    onMoveCategoryId: (packageName: String, categoryId: String) -> Unit = { pkg, id ->
        AppCategory.fromId(id)?.let { onMoveCategory(pkg, it) }
    },
    onRenameApp: (packageName: String, newLabel: String?) -> Unit = { _, _ -> },
    onEditAppIcon: (packageName: String, override: CustomIconOverride?) -> Unit = { _, _ -> },
    onRequestHideApp: (AppInfo) -> Unit,
    onOpenAppInfo: (packageName: String) -> Unit,
    onRequestUninstall: (packageName: String) -> Unit,
    onGesture: (GestureAction, String?) -> Unit,
    onSetDockSlot: (pageIndex: Int, slotIndex: Int, packageName: String?) -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    onHapticFeedback: () -> Unit,
    onDrawerDragStart: () -> Unit = {},
    onDrawerDragProgress: (Float) -> Unit = {},
    onDrawerDragEnd: (shouldOpen: Boolean, velocityYPxPerSec: Float) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val dockPageCount = uiState.dockPages.size.coerceAtLeast(1)
    val wrapDock = uiState.settings.wrapDockSwipe && dockPageCount > 1
    val dockPagerCount = if (wrapDock) dockPageCount * 1000 else dockPageCount
    val initialDockPage = if (wrapDock) {
        (dockPagerCount / 2) - ((dockPagerCount / 2) % dockPageCount)
    } else {
        0
    }
    val pagerState = rememberPagerState(initialPage = initialDockPage) { dockPagerCount }
    fun dockIndexForPage(page: Int): Int {
        val mod = page % dockPageCount
        return if (mod < 0) mod + dockPageCount else mod
    }
    LaunchedEffect(wrapDock, dockPageCount) {
        val target = if (wrapDock) initialDockPage else dockIndexForPage(pagerState.currentPage)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }
    var showHomeMenu by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showShortcutPicker by remember { mutableStateOf(false) }
    var creatingHomeFolder by remember { mutableStateOf(false) }
    var movingShortcutId by remember { mutableStateOf<String?>(null) }
    var movingFolderId by remember { mutableStateOf<String?>(null) }
    var openHomeFolderId by remember { mutableStateOf<String?>(null) }
    var actionHomeFolder by remember { mutableStateOf<HomeFolderItem?>(null) }
    var renamingHomeFolder by remember { mutableStateOf<HomeFolderItem?>(null) }
    var coloringHomeFolder by remember { mutableStateOf<HomeFolderItem?>(null) }
    var addingAppsHomeFolderId by remember { mutableStateOf<String?>(null) }
    var homeFolderAppAction by remember { mutableStateOf<Pair<AppInfo, String>?>(null) }
    var homeFolderReorderPackage by remember { mutableStateOf<String?>(null) }
    var actionHomeShortcut by remember { mutableStateOf<HomeShortcutItem?>(null) }
    var editedSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var actionDockApp by remember { mutableStateOf<Triple<AppInfo, Int, Int>?>(null) }
    var pickingFolderFor by remember { mutableStateOf<FolderTarget?>(null) }
    val ownDragController = remember { HomeDragController() }
    val dragController = externalDragController ?: ownDragController
    val latestApplyDrop by rememberUpdatedState(onApplyHomeDrop)
    SideEffect {
        dragController.onDrop = { payload, target -> latestApplyDrop(payload.source, target) }
    }
    var namingFolderFor by remember { mutableStateOf<FolderTarget?>(null) }
    var gestureGuideState by remember { mutableStateOf(GestureGuideState()) }
    val hiddenPackages = remember(uiState.hiddenApps) {
        uiState.hiddenApps.map { it.packageName }.toSet()
    }
    val badgeCounts = if (uiState.settings.showNotificationBadges) {
        NotificationBadgeStore.countsByPackage.collectAsState().value
    } else {
        emptyMap()
    }
    val swipeUp by rememberUpdatedState {
        onGesture(uiState.settings.swipeUpAction, uiState.settings.swipeUpAppPackage)
    }
    val swipeDown by rememberUpdatedState {
        onGesture(uiState.settings.swipeDownAction, uiState.settings.swipeDownAppPackage)
    }
    val swipeLeft by rememberUpdatedState {
        onGesture(uiState.settings.swipeLeftAction, uiState.settings.swipeLeftAppPackage)
    }
    val swipeRight by rememberUpdatedState {
        onGesture(uiState.settings.swipeRightAction, uiState.settings.swipeRightAppPackage)
    }
    val doubleTap by rememberUpdatedState {
        onGesture(uiState.settings.doubleTapAction, uiState.settings.doubleTapAppPackage)
    }
    val hapticFeedback by rememberUpdatedState(onHapticFeedback)
    val currentSwipeUpAction by rememberUpdatedState(uiState.settings.swipeUpAction)
    val currentOnDrawerDragStart by rememberUpdatedState(onDrawerDragStart)
    val currentOnDrawerDragProgress by rememberUpdatedState(onDrawerDragProgress)
    val currentOnDrawerDragEnd by rememberUpdatedState(onDrawerDragEnd)
    val currentEditingWidgetId by rememberUpdatedState(editingWidgetId)
    val currentMovingShortcutId by rememberUpdatedState(movingShortcutId)
    val currentMovingFolderId by rememberUpdatedState(movingFolderId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (currentEditingWidgetId != null) onExitWidgetEditMode()
                        if (currentMovingShortcutId != null) movingShortcutId = null
                        if (currentMovingFolderId != null) movingFolderId = null
                    },
                    onDoubleTap = {
                        if (currentEditingWidgetId != null || currentMovingShortcutId != null || currentMovingFolderId != null) {
                            onExitWidgetEditMode()
                            movingShortcutId = null
                            movingFolderId = null
                        } else {
                            doubleTap()
                        }
                    },
                    onLongPress = {
                        hapticFeedback()
                        if (currentEditingWidgetId != null || currentMovingShortcutId != null || currentMovingFolderId != null) {
                            onExitWidgetEditMode()
                            movingShortcutId = null
                            movingFolderId = null
                        } else {
                            showHomeMenu = true
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                val threshold = 60.dp.toPx()
                val axisLockSlop = 12.dp.toPx()
                val guideShowSlop = 8.dp.toPx()
                val minTravelPx = DrawerDragMath.MIN_TRAVEL_DP.dp.toPx()
                val maxTravelPx = DrawerDragMath.MAX_TRAVEL_DP.dp.toPx()
                val flingVelocityThreshold = DrawerDragMath.FLING_VELOCITY_THRESHOLD_DP_PER_SEC.dp.toPx()
                val velocityTracker = VelocityTracker()
                var totalX = 0f
                var totalY = 0f
                var drawerDragActive = false
                var nonDrawerAxisLocked = false
                var drawerProgress = 0f
                detectDragGestures(
                    onDragStart = {
                        totalX = 0f
                        totalY = 0f
                        drawerDragActive = false
                        nonDrawerAxisLocked = false
                        drawerProgress = 0f
                        gestureGuideState = GestureGuideState()
                        velocityTracker.resetTracking()
                    },
                    onDrag = { change, dragAmount ->
                        totalX += dragAmount.x
                        totalY += dragAmount.y
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        val canEditOrMove = currentEditingWidgetId != null ||
                            currentMovingShortcutId != null ||
                            currentMovingFolderId != null

                        if (!drawerDragActive && !nonDrawerAxisLocked && !canEditOrMove) {
                            if (DrawerDragMath.isDrawerGestureAction(currentSwipeUpAction) &&
                                totalY < 0f &&
                                abs(totalY) >= abs(totalX)
                            ) {
                                drawerDragActive = true
                                currentOnDrawerDragStart()
                            } else if (abs(totalX) > axisLockSlop || totalY > axisLockSlop) {
                                nonDrawerAxisLocked = true
                            }
                        }

                        if (drawerDragActive) {
                            gestureGuideState = GestureGuideState()
                            change.consume()
                            val travelPx = DrawerDragMath.computeTravelPx(
                                containerHeightPx = size.height.toFloat(),
                                minTravelPx = minTravelPx,
                                maxTravelPx = maxTravelPx
                            )
                            drawerProgress = DrawerDragMath.dragDistanceToProgress(
                                upwardDragPx = -totalY,
                                travelPx = travelPx
                            )
                            currentOnDrawerDragProgress(drawerProgress)
                        } else if (!canEditOrMove) {
                            gestureGuideState = computeGestureGuideState(
                                totalX = totalX,
                                totalY = totalY,
                                thresholdPx = threshold,
                                showSlopPx = guideShowSlop,
                                pointerX = change.position.x,
                                pointerY = change.position.y
                            )
                        } else {
                            gestureGuideState = GestureGuideState()
                        }
                    },
                    onDragEnd = {
                        if (drawerDragActive) {
                            val velocityY = velocityTracker.calculateVelocity().y
                            val shouldOpen = DrawerDragMath.shouldOpenDrawerOnRelease(
                                progress = drawerProgress,
                                velocityYPxPerSec = velocityY,
                                flingVelocityThresholdPxPerSec = flingVelocityThreshold
                            )
                            currentOnDrawerDragEnd(shouldOpen, velocityY)
                            if (shouldOpen) {
                                swipeUp()
                            }
                        } else if (currentEditingWidgetId == null && currentMovingShortcutId == null && currentMovingFolderId == null) {
                            if (abs(totalY) >= abs(totalX)) {
                                when {
                                    totalY <= -threshold -> swipeUp()
                                    totalY >= threshold -> swipeDown()
                                }
                            } else {
                                when {
                                    totalX <= -threshold -> swipeLeft()
                                    totalX >= threshold -> swipeRight()
                                }
                            }
                        }
                        drawerDragActive = false
                        nonDrawerAxisLocked = false
                        drawerProgress = 0f
                        gestureGuideState = GestureGuideState()
                    },
                    onDragCancel = {
                        if (drawerDragActive) {
                            currentOnDrawerDragEnd(false, 0f)
                        }
                        drawerDragActive = false
                        nonDrawerAxisLocked = false
                        drawerProgress = 0f
                        gestureGuideState = GestureGuideState()
                    }
                )
            }
    ) {
        val settings = uiState.settings
        val dockShape = RoundedCornerShape(settings.dockCornerRadiusDp.coerceIn(0f, 36f).dp)
        val dockModifier = if (settings.showDockBackground) {
            Modifier.launcherSurface(
                style = settings.surfaceStyle,
                shape = dockShape,
                glassAlpha = settings.dockGlassOpacity,
                tint = if (settings.dockUseCustomColor) Color(settings.dockBackgroundColor) else GlassColors.SurfaceDark,
                useCustomTint = settings.dockUseCustomColor
            )
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Freeform fine-grid Widget & Shortcut Canvas above the dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .homeDropCanvas(dragController)
            ) {
                HomeWidgetCanvas(
                    widgets = uiState.homeWidgets,
                    editingWidgetId = editingWidgetId,
                    getOrCreateHostView = getOrCreateHostView,
                    onEnterEditMode = { id ->
                        movingShortcutId = null
                        onEnterWidgetEditMode(id)
                    },
                    onExitEditMode = onExitWidgetEditMode,
                    onUpdateWidget = onUpdateWidget,
                    onRemoveWidget = onRemoveWidget,
                    onConfigureWidget = onConfigureWidget,
                    modifier = Modifier.fillMaxSize()
                )
                HomeShortcutLayer(
                    shortcuts = uiState.homeShortcuts,
                    resolveApp = uiState::resolveApp,
                    appRepository = appRepository,
                    settings = settings,
                    movingShortcutId = movingShortcutId,
                    onLaunchShortcut = { item ->
                        if (editingWidgetId != null) onExitWidgetEditMode()
                        onLaunchHomeShortcut(item)
                    },
                    onLongPressShortcut = { item ->
                        if (editingWidgetId != null) onExitWidgetEditMode()
                        actionHomeShortcut = item
                    },
                    onUpdateShortcut = onUpdateHomeShortcut,
                    onRemoveShortcut = { id ->
                        if (movingShortcutId == id) movingShortcutId = null
                        onRemoveHomeShortcut(id)
                    },
                    onExitMoveMode = { movingShortcutId = null },
                    modifier = Modifier.fillMaxSize(),
                    dragController = dragController,
                    onHaptic = hapticFeedback
                )
                HomeFolderLayer(
                    folders = uiState.homeFolders.filterNot { it.inDock },
                    resolveApp = uiState::resolveApp,
                    hiddenPackages = hiddenPackages,
                    appRepository = appRepository,
                    settings = settings,
                    movingFolderId = movingFolderId,
                    onOpenFolder = { folder ->
                        if (editingWidgetId != null) onExitWidgetEditMode()
                        movingShortcutId = null
                        movingFolderId = null
                        openHomeFolderId = folder.id
                    },
                    onLongPressFolder = { folder ->
                        if (editingWidgetId != null) onExitWidgetEditMode()
                        actionHomeFolder = folder
                    },
                    onUpdateFolder = onUpdateHomeFolder,
                    onRemoveFolder = { id ->
                        if (movingFolderId == id) movingFolderId = null
                        onDeleteHomeFolder(id)
                    },
                    onExitMoveMode = { movingFolderId = null },
                    modifier = Modifier.fillMaxSize(),
                    dragController = dragController,
                    onHaptic = hapticFeedback
                )
            }

            // Bottom-aligned Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = dockModifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HorizontalPager(state = pagerState) { rawPageIndex ->
                        val pageIndex = dockIndexForPage(rawPageIndex)
                        val slots = uiState.dockPages.getOrNull(pageIndex)?.slots.orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 6.dp,
                                    top = 6.dp,
                                    end = 6.dp,
                                    bottom = if (settings.showDockPageIndicator) 0.dp else 6.dp
                                )
                        ) {
                            val dockCols = settings.dockColumns.coerceIn(4, 7)
                            repeat(dockCols) { slotIndex ->
                                val slotValue = slots.getOrNull(slotIndex)
                                val dockFolder = DockPage.folderIdOf(slotValue)?.let { id ->
                                    uiState.homeFolders.firstOrNull { it.id == id }
                                }
                                val dockFolderApps = dockFolder?.packageNames
                                    ?.filterNot { it in hiddenPackages }
                                    ?.mapNotNull { uiState.resolveApp(it) }
                                    .orEmpty()
                                val app = if (dockFolder != null) {
                                    null
                                } else {
                                    uiState.resolveApp(slotValue?.takeUnless { it in hiddenPackages })
                                }
                                val badgeCount = when {
                                    !settings.showNotificationBadges -> 0
                                    dockFolder != null -> dockFolderApps.sumOf { badgeCounts[it.packageName] ?: 0 }
                                    app != null -> badgeCounts[app.packageName] ?: 0
                                    else -> 0
                                }
                                val manageSlot = {
                                    if (editingWidgetId != null) onExitWidgetEditMode()
                                    when {
                                        dockFolder != null -> actionHomeFolder = dockFolder
                                        app != null -> actionDockApp = Triple(app, pageIndex, slotIndex)
                                        else -> editedSlot = pageIndex to slotIndex
                                    }
                                }
                                DockSlot(
                                    app = app,
                                    folder = dockFolder,
                                    folderApps = dockFolderApps,
                                    pageIndex = pageIndex,
                                    slotIndex = slotIndex,
                                    dragController = dragController,
                                    onHaptic = hapticFeedback,
                                    slotNumber = slotIndex + 1,
                                    appRepository = appRepository,
                                    settings = settings,
                                    badgeCount = badgeCount,
                                    onClick = {
                                        if (editingWidgetId != null) onExitWidgetEditMode()
                                        when {
                                            dockFolder != null -> openHomeFolderId = dockFolder.id
                                            app != null -> onLaunchApp(app)
                                            else -> editedSlot = pageIndex to slotIndex
                                        }
                                    },
                                    onManage = manageSlot,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (settings.showDockPageIndicator) {
                        val activeDockPage = dockIndexForPage(pagerState.currentPage)
                        Row(
                            modifier = Modifier.padding(top = 2.dp, bottom = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(dockPageCount) { page ->
                                val selected = activeDockPage == page
                                val color = if (selected) {
                                    GlassColors.AccentSoft
                                } else {
                                    GlassColors.TextSecondary.copy(alpha = 0.48f)
                                }
                                Box(
                                    Modifier
                                        .size(width = if (selected) 9.dp else 4.dp, height = 4.dp)
                                        .background(color, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }

        HomeGestureGuideOverlay(
            guideState = gestureGuideState,
            uiState = uiState,
            appRepository = appRepository,
            hiddenPackages = hiddenPackages
        )

        if (externalDragController == null) {
            HomeDragOverlay(
                controller = dragController,
                iconSize = 52.dp,
                icon = { payload, size ->
                    DragPayloadIcon(
                        payload = payload,
                        uiState = uiState,
                        hiddenPackages = hiddenPackages,
                        appRepository = appRepository,
                        size = size
                    )
                }
            )
        }
    }

    if (showHomeMenu) {
        val scheme = MaterialTheme.colorScheme
        HomeBottomSheet(onDismiss = { showHomeMenu = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Home screen",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            showHomeMenu = false
                            onOpenSettings()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = scheme.surfaceContainerHighest
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandLess,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = scheme.onSurface
                            )
                            Text(
                                text = "Launcher Settings",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurface
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        showHomeMenu = false
                        onOpenDefaultLauncherSettings()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Set Petal Launcher as default home",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                val quickActions = listOf(
                    Triple("Add Shortcut", Icons.Rounded.AddToHomeScreen) { showShortcutPicker = true },
                    Triple("Add Folder", Icons.Rounded.CreateNewFolder) { creatingHomeFolder = true },
                    Triple("Add Widget", Icons.Rounded.Widgets) { showWidgetPicker = true },
                    Triple("App Drawer", Icons.Rounded.Apps, onOpenDrawer)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    quickActions.forEach { (label, icon, action) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button) {
                                    showHomeMenu = false
                                    action()
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = scheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )

                val settingsLinks = listOf(
                    Triple("Wallpaper", Icons.Rounded.Wallpaper, Color(0xFF4ADE80)) to onOpenWallpaper,
                    Triple("Global appearance", Icons.Rounded.Palette, Color(0xFFFBBF24)) to { onOpenSettingsRoute(SettingsRoute.APPEARANCE) },
                    Triple("Home settings", Icons.Rounded.Home, Color(0xFF60A5FA)) to { onOpenSettingsRoute(SettingsRoute.HOME_SCREEN) },
                    Triple("All settings", Icons.Rounded.Tune, scheme.primary) to onOpenSettings
                )
                settingsLinks.forEach { (meta, action) ->
                    val (label, icon, tint) = meta
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable(role = Role.Button) {
                                showHomeMenu = false
                                action()
                            }
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (creatingHomeFolder) {
        FolderNameDialog(
            title = "New Home folder",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { creatingHomeFolder = false },
            onConfirm = { name ->
                creatingHomeFolder = false
                onCreateHomeFolder(name, emptyList(), null)
            }
        )
    }

    openHomeFolderId?.let { folderId ->
        val folder = uiState.homeFolders.firstOrNull { it.id == folderId }
        if (folder == null) {
            openHomeFolderId = null
        } else {
            val folderApps = folder.packageNames
                .filterNot { it in hiddenPackages }
                .mapNotNull { uiState.resolveApp(it) }
            val asDrawerFolder = DrawerFolder(
                id = folder.id,
                name = folder.name,
                categoryId = "home",
                packageNames = folder.packageNames,
                customColor = folder.customColor
            )
            FolderOpenDialog(
                folder = asDrawerFolder,
                apps = folderApps,
                appRepository = appRepository,
                settings = uiState.settings,
                initialReorderPackage = homeFolderReorderPackage,
                onConsumeInitialReorder = { homeFolderReorderPackage = null },
                onDismiss = { openHomeFolderId = null },
                onLaunchApp = { app ->
                    openHomeFolderId = null
                    onLaunchApp(app)
                },
                onAppActions = { app -> homeFolderAppAction = app to folder.id },
                onReorderApp = { fromPkg, toPkg -> onReorderHomeFolderApp(folder.id, fromPkg, toPkg) },
                onSortApps = { desc -> onSortHomeFolderApps(folder.id, desc) },
                onRenameFolder = { renamingHomeFolder = folder },
                onAddApps = { addingAppsHomeFolderId = folder.id },
                onDeleteFolder = {
                    openHomeFolderId = null
                    onDeleteHomeFolder(folder.id)
                },
                onPickColor = { coloringHomeFolder = folder },
                externalDrag = object : FolderExternalDrag {
                    override fun onDragOutStart(app: AppInfo, screenPointer: Offset, iconCenter: Offset?) {
                        dragController.start(
                            DragPayload(
                                source = DragSource.FolderApp(folder.id, app.packageName),
                                isFolder = false,
                                sourceKey = "folder-app:${folder.id}:${app.packageName}",
                                packageName = app.packageName
                            ),
                            screenPointer,
                            iconCenter
                        )
                    }

                    override fun onDragOutMove(screenPointer: Offset) = dragController.move(screenPointer)

                    override fun onDragOutEnd() {
                        dragController.end()
                        openHomeFolderId = null
                    }

                    override fun onDragOutCancel() {
                        dragController.cancel()
                        openHomeFolderId = null
                    }
                }
            )
        }
    }

    actionHomeFolder?.let { folder ->
        val asDrawerFolder = DrawerFolder(
            id = folder.id,
            name = folder.name,
            categoryId = "home",
            packageNames = folder.packageNames,
            customColor = folder.customColor
        )
        FolderActionsDialog(
            folder = asDrawerFolder,
            onDismiss = { actionHomeFolder = null },
            onRename = { renamingHomeFolder = folder },
            onAddApps = { addingAppsHomeFolderId = folder.id },
            onMoveIcon = {
                if (folder.inDock) onMoveDockFolderToHome(folder.id) else onMoveHomeFolderToDock(folder.id)
            },
            onDelete = { onDeleteHomeFolder(folder.id) },
            onPickColor = { coloringHomeFolder = folder },
            moveLabel = if (folder.inDock) "Move to home" else "Move to dock",
            moveIcon = if (folder.inDock) Icons.Rounded.AddToHomeScreen else Icons.Outlined.Dock,
            subtitle = if (folder.inDock) "Dock folder" else "Home folder"
        )
    }

    renamingHomeFolder?.let { folder ->
        FolderNameDialog(
            title = "Rename folder",
            initialName = folder.name,
            confirmLabel = "Save",
            onDismiss = { renamingHomeFolder = null },
            onConfirm = { newName ->
                renamingHomeFolder = null
                onRenameHomeFolder(folder.id, newName)
            }
        )
    }

    coloringHomeFolder?.let { folder ->
        FolderColorPickerDialog(
            folderName = folder.name,
            currentColor = folder.customColor,
            onDismiss = { coloringHomeFolder = null },
            onSelectColor = { argb -> onSetHomeFolderColor(folder.id, argb) }
        )
    }

    addingAppsHomeFolderId?.let { folderId ->
        val folder = uiState.homeFolders.firstOrNull { it.id == folderId }
        if (folder == null) {
            addingAppsHomeFolderId = null
        } else {
            val visibleApps = remember(uiState.allApps, hiddenPackages) {
                uiState.allApps
                    .filterNot { it.packageName in hiddenPackages }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase() }
            }
            val asDrawerFolder = DrawerFolder(
                id = folder.id,
                name = folder.name,
                categoryId = "home",
                packageNames = folder.packageNames,
                customColor = folder.customColor
            )
            AddAppsToFolderDialog(
                folder = asDrawerFolder,
                candidateApps = visibleApps,
                appRepository = appRepository,
                settings = uiState.settings,
                onDismiss = { addingAppsHomeFolderId = null },
                onToggleApp = { pkg, inFolder ->
                    if (inFolder) onRemoveAppFromHomeFolder(folder.id, pkg)
                    else onAddAppToHomeFolder(folder.id, pkg)
                }
            )
        }
    }

    homeFolderAppAction?.let { (app, folderId) ->
        AppActionDialog(
            app = app,
            appRepository = appRepository,
            settings = uiState.settings,
            onDismiss = { homeFolderAppAction = null },
            onLaunchShortcut = onLaunchShortcut,
            onAddShortcutToHome = onAddShortcutToHome,
            onMoveCategory = { category -> onMoveCategory(app.packageName, category) },
            onMoveCategoryId = { catId -> onMoveCategoryId(app.packageName, catId) },
            onRenameApp = { newLabel -> onRenameApp(app.packageName, newLabel) },
            onEditAppIcon = { override -> onEditAppIcon(app.packageName, override) },
            onRemoveFromFolder = { onRemoveAppFromHomeFolder(folderId, app.packageName) },
            onMoveIcon = { homeFolderReorderPackage = app.packageName },
            onRequestHideApp = { onRequestHideApp(app) },
            onOpenAppInfo = { onOpenAppInfo(app.packageName) },
            onRequestUninstall = { onRequestUninstall(app.packageName) }
        )
    }

    if (showWidgetPicker) {
        WidgetPickerSheet(
            onDismiss = { showWidgetPicker = false },
            onPickWidget = { providerInfo ->
                showWidgetPicker = false
                onPickWidget(providerInfo)
            }
        )
    }

    if (showShortcutPicker) {
        val visibleApps = remember(uiState.allApps, hiddenPackages) {
            uiState.allApps
                .filterNot { it.packageName in hiddenPackages }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }
        HomeShortcutPickerSheet(
            visibleApps = visibleApps,
            appRepository = appRepository,
            settings = uiState.settings,
            onDismiss = { showShortcutPicker = false },
            onPickApp = onAddAppToHome,
            onPickShortcut = onAddShortcutToHome
        )
    }

    actionHomeShortcut?.let { item ->
        val app = uiState.resolveApp(item.packageName)
        if (item.shortcutId == null && app != null) {
            AppActionDialog(
                app = app,
                appRepository = appRepository,
                settings = uiState.settings,
                onDismiss = { actionHomeShortcut = null },
                onLaunchShortcut = onLaunchShortcut,
                onAddShortcutToHome = onAddShortcutToHome,
                onMoveCategory = { category -> onMoveCategory(app.packageName, category) },
                onMoveCategoryId = { catId -> onMoveCategoryId(app.packageName, catId) },
                onRenameApp = { newLabel -> onRenameApp(app.packageName, newLabel) },
                onEditAppIcon = { override -> onEditAppIcon(app.packageName, override) },
                onAddToFolder = { pickingFolderFor = FolderTarget.HomeApp(item.id, app) },
                onRemoveFromHome = { onRemoveHomeShortcut(item.id) },
                onRequestHideApp = { onRequestHideApp(app) },
                onOpenAppInfo = { onOpenAppInfo(app.packageName) },
                onRequestUninstall = { onRequestUninstall(app.packageName) }
            )
        } else {
            PinnedShortcutActionDialog(
                item = item,
                app = app,
                onDismiss = { actionHomeShortcut = null },
                onMove = { movingShortcutId = item.id },
                onRemove = { onRemoveHomeShortcut(item.id) },
                onOpenAppInfo = { onOpenAppInfo(item.packageName) }
            )
        }
    }

    actionDockApp?.let { (app, pageIndex, slotIndex) ->
        val packageName = app.packageName
        AppActionDialog(
            app = app,
            appRepository = appRepository,
            settings = uiState.settings,
            dockSlot = pageIndex to slotIndex,
            onDismiss = { actionDockApp = null },
            onLaunchShortcut = onLaunchShortcut,
            onAddShortcutToHome = onAddShortcutToHome,
            onAddAppToHome = { onAddAppToHome(app) },
            onMoveCategory = { category -> onMoveCategory(packageName, category) },
            onMoveCategoryId = { catId -> onMoveCategoryId(packageName, catId) },
            onRenameApp = { newLabel -> onRenameApp(packageName, newLabel) },
            onEditAppIcon = { override -> onEditAppIcon(packageName, override) },
            onAddToFolder = { pickingFolderFor = FolderTarget.Dock(pageIndex, slotIndex, app) },
            onReplaceDockSlot = { editedSlot = pageIndex to slotIndex },
            onRemoveFromDock = { onSetDockSlot(pageIndex, slotIndex, null) },
            onRequestHideApp = { onRequestHideApp(app) },
            onOpenAppInfo = { onOpenAppInfo(packageName) },
            onRequestUninstall = { onRequestUninstall(packageName) }
        )
    }

    editedSlot?.let { (pageIndex, slotIndex) ->
        val assignedPackage = uiState.dockPages.getOrNull(pageIndex)?.slots?.getOrNull(slotIndex)
        val visibleApps = remember(uiState.allApps, hiddenPackages) {
            uiState.allApps
                .filterNot { it.packageName in hiddenPackages }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }
        DockAppPicker(
            apps = visibleApps,
            assignedPackage = assignedPackage,
            appRepository = appRepository,
            settings = uiState.settings,
            onDismiss = { editedSlot = null },
            onAssign = { packageName ->
                editedSlot = null
                onSetDockSlot(pageIndex, slotIndex, packageName)
            },
            onCreateFolder = {
                editedSlot = null
                namingFolderFor = FolderTarget.Dock(pageIndex, slotIndex, app = null)
            }
        )
    }

    pickingFolderFor?.let { target ->
        val app = target.app
        val folders = uiState.homeFolders
        if (app == null || folders.isEmpty()) {
            // Nothing to pick from: go straight to naming a new folder.
            LaunchedEffect(target) {
                pickingFolderFor = null
                namingFolderFor = target
            }
        } else {
            PickFolderForAppDialog(
                app = app,
                folders = folders.map { folder ->
                    DrawerFolder(
                        id = folder.id,
                        name = if (folder.inDock) "${folder.name} (Dock)" else folder.name,
                        categoryId = "home",
                        packageNames = folder.packageNames,
                        customColor = folder.customColor
                    )
                },
                onDismiss = { pickingFolderFor = null },
                onPickFolder = { picked ->
                    when (target) {
                        is FolderTarget.HomeApp -> onMoveHomeShortcutIntoFolder(target.shortcutItemId, picked.id)
                        is FolderTarget.Dock -> onMoveDockAppIntoFolder(target.pageIndex, target.slotIndex, picked.id)
                    }
                },
                onCreateNewFolder = { namingFolderFor = target }
            )
        }
    }

    namingFolderFor?.let { target ->
        FolderNameDialog(
            title = if (target is FolderTarget.Dock) "New dock folder" else "New Home folder",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { namingFolderFor = null },
            onConfirm = { name ->
                namingFolderFor = null
                when (target) {
                    is FolderTarget.HomeApp -> onCreateHomeFolderFromShortcut(target.shortcutItemId, name)
                    is FolderTarget.Dock -> onCreateDockFolder(
                        target.pageIndex,
                        target.slotIndex,
                        name,
                        listOfNotNull(target.app?.packageName)
                    )
                }
            }
        )
    }
}

/** Where an "Add to folder" action came from, so the chosen folder can absorb that app. */
private sealed interface FolderTarget {
    val app: AppInfo?

    data class HomeApp(val shortcutItemId: String, override val app: AppInfo) : FolderTarget

    data class Dock(val pageIndex: Int, val slotIndex: Int, override val app: AppInfo?) : FolderTarget
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlot(
    app: AppInfo?,
    folder: HomeFolderItem? = null,
    folderApps: List<AppInfo> = emptyList(),
    slotNumber: Int,
    appRepository: AppRepository,
    settings: LauncherSettings,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
    pageIndex: Int = 0,
    slotIndex: Int = 0,
    dragController: HomeDragController? = null,
    onHaptic: () -> Unit = {}
) {
    val dragKey = dockDragKey(pageIndex, slotIndex)
    val hovered = dragController?.hoverKey == dragKey
    val hidden = dragController?.isHidden(dragKey) == true
    val dockCols = settings.dockColumns.coerceIn(4, 7)
    val maxForCols = when {
        dockCols >= 7 -> 42
        dockCols == 6 -> 48
        else -> 60
    }
    val iconSize = settings.dockIconSizeDp.coerceIn(38, maxForCols).dp
    val description = folder?.let { "${it.name} folder" } ?: app?.label ?: "Add app to slot $slotNumber"
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (dragController != null) {
                    Modifier.homeDragSource(
                        controller = dragController,
                        payload = {
                            if (app == null && folder == null) {
                                null
                            } else {
                                DragPayload(
                                    source = DragSource.DockSlot(pageIndex, slotIndex),
                                    isFolder = folder != null,
                                    sourceKey = dragKey,
                                    packageName = app?.packageName,
                                    folderId = folder?.id
                                )
                            }
                        },
                        onTap = onClick,
                        onLongPress = onManage,
                        onLongPressHaptic = onHaptic
                    )
                } else {
                    Modifier.combinedClickable(
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onManage,
                        onLongClickLabel = "Manage dock slot"
                    )
                }
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer { alpha = if (hidden) 0f else 1f }
                    .then(
                        if (dragController != null) {
                            Modifier
                                .homeDropTarget(
                                    controller = dragController,
                                    key = dragKey,
                                    target = DropTarget.DockSlot(pageIndex, slotIndex),
                                    occupiedByApp = app != null || folder != null
                                )
                                .dropHoverHighlight(hovered = hovered, absorbs = app != null || folder != null)
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (folder != null) {
                    HomeFolderIcon(
                        folder = folder,
                        apps = folderApps,
                        appRepository = appRepository,
                        settings = settings,
                        size = iconSize,
                        badgeCount = badgeCount
                    )
                } else if (app != null) {
                    AdaptiveAppIcon(
                        app = app,
                        appRepository = appRepository,
                        appearance = settings.iconAppearance,
                        size = iconSize,
                        badgeCount = badgeCount,
                        showBadgeCount = settings.showNotificationCount
                    )
                } else {
                    Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color.White.copy(alpha = 0.05f), CircleShape)
                                .border(1.dp, GlassColors.TextSecondary.copy(alpha = 0.24f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = GlassColors.TextSecondary
                            )
                        }
                    }
                }
            }
            if (settings.showDockLabels) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = folder?.name ?: app?.label.orEmpty(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        shadow = Shadow(Color.Black, Offset(0f, 1f), blurRadius = 3f)
                    ),
                    color = GlassColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DockAppPicker(
    apps: List<AppInfo>,
    assignedPackage: String?,
    appRepository: AppRepository,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onAssign: (String?) -> Unit,
    onCreateFolder: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    SmartPickerDialog(
        title = "Choose a dock app",
        query = query,
        onQueryChange = { query = it },
        onDismiss = onDismiss,
        searchPlaceholder = "Search apps",
        trailingHeaderAction = if (assignedPackage != null) {
            {
                TextButton(onClick = { onAssign(null) }) { Text("Clear slot") }
            }
        } else {
            null
        }
    ) {
        if (filtered.isEmpty()) {
            item {
                Text(
                    text = "No visible apps available.",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    color = scheme.onSurfaceVariant
                )
            }
        } else {
            if (query.isBlank()) {
                item(key = "new-folder") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClick = onCreateFolder)
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(scheme.secondaryContainer, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CreateNewFolder,
                                contentDescription = null,
                                tint = scheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = "New folder",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface
                        )
                    }
                }
            }
            item { SmartPickerSectionHeader("Apps") }
            items(filtered, key = { it.componentKey }) { app ->
                val selected = app.packageName == assignedPackage
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onAssign(app.packageName) }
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) scheme.primary else scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) {
                            Text(
                                text = "Currently assigned",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeBottomSheet(
    onDismiss: () -> Unit,
    fullHeight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fullHeight) Modifier.fillMaxHeight(0.92f) else Modifier)
                .padding(bottom = 8.dp),
            content = content
        )
    }
}

fun dockDragKey(pageIndex: Int, slotIndex: Int) = "dock:$pageIndex:$slotIndex"

/** Icon drawn under the finger and in drop animations. */
@Composable
internal fun DragPayloadIcon(
    payload: DragPayload,
    uiState: LauncherUiState,
    hiddenPackages: Set<String>,
    appRepository: AppRepository,
    size: Dp
) {
    val settings = uiState.settings
    val folder = payload.folderId?.let { id ->
        uiState.homeFolders.firstOrNull { it.id == id }
            ?: uiState.drawerFolders.firstOrNull { it.id == id }?.let { drawerFolder ->
                HomeFolderItem(
                    id = drawerFolder.id,
                    name = drawerFolder.name,
                    packageNames = drawerFolder.packageNames,
                    customColor = drawerFolder.customColor
                )
            }
    }
    if (folder != null) {
        HomeFolderIcon(
            folder = folder,
            apps = folder.packageNames.filterNot { it in hiddenPackages }.mapNotNull { uiState.resolveApp(it) },
            appRepository = appRepository,
            settings = settings,
            size = size
        )
        return
    }
    val packageName = payload.packageName
    val app = uiState.resolveApp(packageName)
    if (app != null) {
        AdaptiveAppIcon(app = app, appRepository = appRepository, appearance = settings.iconAppearance, size = size)
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
        )
    }
}
