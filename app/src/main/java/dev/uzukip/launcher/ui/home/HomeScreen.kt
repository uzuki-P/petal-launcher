package dev.uzukip.launcher.ui.home

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.components.AppActionDialog
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import dev.uzukip.launcher.ui.theme.launcherSurface
import dev.uzukip.launcher.ui.widgets.HomeWidgetCanvas
import dev.uzukip.launcher.ui.widgets.PetalAppWidgetHostView
import dev.uzukip.launcher.ui.widgets.WidgetPickerSheet

@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    editingWidgetId: Int?,
    getOrCreateHostView: (Int, AppWidgetProviderInfo) -> PetalAppWidgetHostView,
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
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onMoveCategory: (packageName: String, category: AppCategory) -> Unit,
    onRequestHideApp: (AppInfo) -> Unit,
    onOpenAppInfo: (packageName: String) -> Unit,
    onRequestUninstall: (packageName: String) -> Unit,
    onGesture: (GestureAction) -> Unit,
    onSetDockSlot: (pageIndex: Int, slotIndex: Int, packageName: String?) -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState { 2 }
    var showHomeMenu by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showShortcutPicker by remember { mutableStateOf(false) }
    var movingShortcutId by remember { mutableStateOf<String?>(null) }
    var actionHomeShortcut by remember { mutableStateOf<HomeShortcutItem?>(null) }
    var editedSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var actionDockApp by remember { mutableStateOf<Triple<AppInfo, Int, Int>?>(null) }
    val hiddenPackages = remember(uiState.hiddenApps) {
        uiState.hiddenApps.map { it.packageName }.toSet()
    }
    val openDrawer by rememberUpdatedState(onOpenDrawer)
    val swipeDown by rememberUpdatedState { onGesture(uiState.settings.swipeDownAction) }
    val doubleTap by rememberUpdatedState { onGesture(uiState.settings.doubleTapAction) }
    val currentEditingWidgetId by rememberUpdatedState(editingWidgetId)
    val currentMovingShortcutId by rememberUpdatedState(movingShortcutId)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (currentEditingWidgetId != null) onExitWidgetEditMode()
                        if (currentMovingShortcutId != null) movingShortcutId = null
                    },
                    onDoubleTap = {
                        if (currentEditingWidgetId != null || currentMovingShortcutId != null) {
                            onExitWidgetEditMode()
                            movingShortcutId = null
                        } else {
                            doubleTap()
                        }
                    },
                    onLongPress = {
                        if (currentEditingWidgetId != null || currentMovingShortcutId != null) {
                            onExitWidgetEditMode()
                            movingShortcutId = null
                        } else {
                            showHomeMenu = true
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                val threshold = 60.dp.toPx()
                var distance = 0f
                detectVerticalDragGestures(
                    onDragStart = { distance = 0f },
                    onVerticalDrag = { _, delta -> distance += delta },
                    onDragEnd = {
                        if (currentEditingWidgetId == null && currentMovingShortcutId == null) {
                            when {
                                distance <= -threshold -> openDrawer()
                                distance >= threshold -> swipeDown()
                            }
                        }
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
                    modifier = Modifier.fillMaxSize()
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
                    HorizontalPager(state = pagerState) { pageIndex ->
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
                            repeat(DockPage.DOCK_COLUMNS) { slotIndex ->
                                val packageName = slots.getOrNull(slotIndex)
                                val app = uiState.resolveApp(
                                    packageName?.takeUnless { it in hiddenPackages }
                                )
                                val manageSlot = {
                                    if (editingWidgetId != null) onExitWidgetEditMode()
                                    if (app != null) {
                                        actionDockApp = Triple(app, pageIndex, slotIndex)
                                    } else {
                                        editedSlot = pageIndex to slotIndex
                                    }
                                }
                                DockSlot(
                                    app = app,
                                    slotNumber = slotIndex + 1,
                                    appRepository = appRepository,
                                    settings = settings,
                                    onClick = {
                                        if (editingWidgetId != null) onExitWidgetEditMode()
                                        if (app == null) editedSlot = pageIndex to slotIndex
                                        else onLaunchApp(app)
                                    },
                                    onManage = manageSlot,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (settings.showDockPageIndicator) {
                        Row(
                            modifier = Modifier.padding(top = 2.dp, bottom = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(pagerState.pageCount) { page ->
                                val selected = pagerState.currentPage == page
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
    }

    if (showHomeMenu) {
        HomeBottomSheet(onDismiss = { showHomeMenu = false }) {
            val actions = listOf(
                Triple("Add Shortcut", Icons.Rounded.AddToHomeScreen) { showShortcutPicker = true },
                Triple("Add Widget", Icons.Rounded.Widgets) { showWidgetPicker = true },
                Triple("App Drawer", Icons.Rounded.Apps, onOpenDrawer),
                Triple("Launcher Settings", Icons.Rounded.Tune, onOpenSettings),
                Triple("Wallpaper", Icons.Rounded.Wallpaper, onOpenWallpaper),
                Triple("Default Launcher", Icons.Rounded.Home, onOpenDefaultLauncherSettings)
            )
            LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
                items(actions) { (label, icon, action) ->
                    ListItem(
                        headlineContent = { Text(label) },
                        leadingContent = { Icon(icon, contentDescription = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable(role = Role.Button) {
                            showHomeMenu = false
                            action()
                        }
                    )
                }
            }
        }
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
                onMoveIcon = { movingShortcutId = item.id },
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
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlot(
    app: AppInfo?,
    slotNumber: Int,
    appRepository: AppRepository,
    settings: LauncherSettings,
    onClick: () -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val description = app?.label ?: "Add app to slot $slotNumber"
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onManage,
                onLongClickLabel = "Manage dock slot"
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (app != null) {
                AdaptiveAppIcon(app, appRepository, settings.iconAppearance, size = 52.dp)
            } else {
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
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
            if (settings.showDockLabels) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = app?.label.orEmpty(),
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
    onAssign: (String?) -> Unit
) {
    HomeBottomSheet(onDismiss = onDismiss) {
        LazyColumn(Modifier.heightIn(max = 440.dp)) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Choose a dock app",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (assignedPackage != null) {
                        TextButton(onClick = { onAssign(null) }) { Text("Clear slot") }
                    }
                }
            }
            if (apps.isEmpty()) {
                item {
                    Text(
                        text = "No visible apps available.",
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(apps, key = { it.packageName }) { app ->
                ListItem(
                    headlineContent = { Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingContent = {
                        AdaptiveAppIcon(
                            app = app,
                            appRepository = appRepository,
                            appearance = settings.iconAppearance,
                            size = 36.dp,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button) { onAssign(app.packageName) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            content = content
        )
    }
}
