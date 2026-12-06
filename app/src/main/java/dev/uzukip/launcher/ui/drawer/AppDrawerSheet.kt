package dev.uzukip.launcher.ui.drawer

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.DrawerGridEntry
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SurfaceStyle
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.components.AppActionDialog
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import dev.uzukip.launcher.ui.theme.launcherSurface
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun AppDrawerSheet(
    uiState: LauncherUiState,
    appRepository: AppRepository,
    onClose: () -> Unit,
    onSelectCategory: (AppCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearchFocusRequest: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onAddAppToHome: (AppInfo) -> Unit,
    onAddShortcutToHome: (AppShortcutItem) -> Unit,
    onMoveCategory: (packageName: String, category: AppCategory) -> Unit,
    onPinToDock: (packageName: String, pageIndex: Int) -> Unit,
    onRequestHideApp: (AppInfo) -> Unit,
    onOpenAppInfo: (packageName: String) -> Unit,
    onRequestUninstall: (packageName: String) -> Unit,
    onCreateFolder: (name: String, category: AppCategory, initialPackages: List<String>) -> Unit,
    onRenameFolder: (folderId: String, newName: String) -> Unit,
    onDeleteFolder: (folderId: String) -> Unit,
    onAddAppToFolder: (folderId: String, packageName: String) -> Unit,
    onRemoveAppFromFolder: (folderId: String, packageName: String) -> Unit,
    onEnableCustomOrder: (AppCategory) -> Unit,
    onReorderCategoryEntry: (AppCategory, fromKey: String, toKey: String) -> Unit,
    onResetCategoryAutoSort: (AppCategory) -> Unit,
    onOpenHiddenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = AppCategory.entries
    val pagerState = rememberPagerState(initialPage = uiState.selectedCategory.ordinal) { categories.size }
    val coroutineScope = rememberCoroutineScope()
    var searchExpanded by remember { mutableStateOf(uiState.focusSearchOnOpen || uiState.searchQuery.isNotBlank()) }
    val searching = searchExpanded || uiState.searchQuery.isNotBlank()
    val searchResults = if (uiState.searchQuery.isNotBlank()) uiState.searchResults else emptyList()
    val focusManager = LocalFocusManager.current
    val selectCategory by rememberUpdatedState(onSelectCategory)
    val closeDrawer by rememberUpdatedState(onClose)

    // Dialog & reorder states
    var actionApp by remember { mutableStateOf<Pair<AppInfo, String?>?>(null) } // (app, folderIdOrNull)
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var actionFolder by remember { mutableStateOf<DrawerFolder?>(null) }
    var creatingFolderFor by remember { mutableStateOf<Pair<AppCategory, List<String>>?>(null) }
    var renamingFolder by remember { mutableStateOf<DrawerFolder?>(null) }
    var addingAppsFolderId by remember { mutableStateOf<String?>(null) }
    var pickingFolderForApp by remember { mutableStateOf<AppInfo?>(null) }

    // Smart Launcher-style custom reorder mode + sort-protection prompt
    var reorderingCategory by remember { mutableStateOf<AppCategory?>(null) }
    var selectedMoveKey by remember { mutableStateOf<String?>(null) }
    var pendingSortProtection by remember { mutableStateOf<Pair<AppCategory, String?>?>(null) }

    fun requestReorder(category: AppCategory, preselectKey: String? = null) {
        if (category in uiState.customOrderedCategories) {
            reorderingCategory = category
            selectedMoveKey = preselectKey
        } else {
            pendingSortProtection = category to preselectKey
        }
    }

    val openAppActions: (AppInfo, String?) -> Unit = { app, folderId ->
        focusManager.clearFocus()
        actionApp = app to folderId
    }

    LaunchedEffect(uiState.focusSearchOnOpen) {
        if (uiState.focusSearchOnOpen) {
            searchExpanded = true
        }
    }

    // Sync settled page -> ViewModel without restarting on uiState.selectedCategory changes (zero swipe lag!)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val cat = categories[page]
            if (reorderingCategory != null && reorderingCategory != cat) {
                reorderingCategory = null
                selectedMoveKey = null
            }
            selectCategory(cat)
        }
    }

    val density = LocalDensity.current
    val closePullThresholdPx = with(density) { 64.dp.toPx() }
    val instantClosePullPx = with(density) { 128.dp.toPx() }
    var pullDownPx by remember { mutableFloatStateOf(0f) }
    val animatedPullOffset by animateFloatAsState(
        targetValue = (pullDownPx * 0.45f).coerceIn(0f, 160f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "drawerPullDown"
    )
    var closedByPull by remember { mutableStateOf(false) }

    val pullToCloseConnection = remember(closePullThresholdPx, instantClosePullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && pullDownPx > 0f && available.y < 0f) {
                    val consumedY = available.y.coerceAtLeast(-pullDownPx)
                    pullDownPx = (pullDownPx + consumedY).coerceAtLeast(0f)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && !closedByPull) {
                    pullDownPx += available.y
                    if (pullDownPx >= instantClosePullPx) {
                        closedByPull = true
                        pullDownPx = 0f
                        closeDrawer()
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!closedByPull && (pullDownPx >= closePullThresholdPx || (pullDownPx > 8f && available.y > 600f))) {
                    closedByPull = true
                    pullDownPx = 0f
                    closeDrawer()
                    return available
                }
                pullDownPx = 0f
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!closedByPull && available.y > 900f) {
                    closedByPull = true
                    pullDownPx = 0f
                    closeDrawer()
                } else {
                    pullDownPx = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val surfaceStyle = uiState.settings.surfaceStyle
    val drawerScrimColor = when (surfaceStyle) {
        SurfaceStyle.GLASS -> Color(0xC80D111C)
        SurfaceStyle.FLAT -> Color(0xF50E1118)
        SurfaceStyle.MATERIAL_EXPRESSIVE -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    }
    val drawerPrimaryText = if (surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE) {
        MaterialTheme.colorScheme.onSurface
    } else {
        GlassColors.TextPrimary
    }
    val drawerSecondaryText = if (surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        GlassColors.TextSecondary
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationY = animatedPullOffset }
            .background(drawerScrimColor)
            .nestedScroll(pullToCloseConnection)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    waitForUpOrCancellation()
                    if (!closedByPull && pullDownPx >= closePullThresholdPx) {
                        closedByPull = true
                        pullDownPx = 0f
                        closeDrawer()
                    } else {
                        pullDownPx = 0f
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (searching) {
                val resultsToShow = if (uiState.searchQuery.isNotBlank()) {
                    searchResults.map { DrawerGridEntry.AppEntry(it) }
                } else {
                    uiState.drawerEntriesByCategory[categories[pagerState.currentPage]].orEmpty()
                }
                DrawerGrid(
                    entries = resultsToShow,
                    appRepository = appRepository,
                    settings = uiState.settings,
                    stackFromBottom = true,
                    bottomRightFlow = uiState.settings.bottomRightIconFlow,
                    isReordering = false,
                    selectedMoveKey = null,
                    emptyHint = "No apps match your search.",
                    header = {
                        InlineSearchHeader(
                            query = uiState.searchQuery,
                            surfaceStyle = surfaceStyle,
                            primaryText = drawerPrimaryText,
                            secondaryText = drawerSecondaryText,
                            focusOnOpen = uiState.focusSearchOnOpen || searchExpanded,
                            onQueryChange = onSearchQueryChange,
                            onFocusRequestHandled = onClearSearchFocusRequest,
                            onOpenHiddenVault = onOpenHiddenVault,
                            onCloseSearch = {
                                focusManager.clearFocus()
                                onSearchQueryChange("")
                                searchExpanded = false
                            }
                        )
                    },
                    primaryText = drawerPrimaryText,
                    secondaryText = drawerSecondaryText,
                    onLaunchApp = onLaunchApp,
                    onAppActions = { app -> openAppActions(app, null) },
                    onOpenFolder = { folder -> openFolderId = folder.id },
                    onFolderActions = { folder -> actionFolder = folder },
                    onTapEntryInReorder = {}
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val category = categories[page]
                    val entries = uiState.drawerEntriesByCategory[category].orEmpty()
                    val isReorderingThis = reorderingCategory == category
                    val isCustomOrdered = category in uiState.customOrderedCategories
                    DrawerGrid(
                        entries = entries,
                        appRepository = appRepository,
                        settings = uiState.settings,
                        stackFromBottom = uiState.settings.stackFromBottom,
                        bottomRightFlow = uiState.settings.bottomRightIconFlow,
                        isReordering = isReorderingThis,
                        selectedMoveKey = if (isReorderingThis) selectedMoveKey else null,
                        emptyHint = "No apps in ${category.label}. Long-press any app to move it here.",
                        header = {
                            if (isReorderingThis) {
                                ReorderBanner(
                                    hasSelection = selectedMoveKey != null,
                                    primaryText = drawerPrimaryText,
                                    secondaryText = drawerSecondaryText,
                                    onAutoSort = {
                                        reorderingCategory = null
                                        selectedMoveKey = null
                                        onResetCategoryAutoSort(category)
                                    },
                                    onDone = {
                                        reorderingCategory = null
                                        selectedMoveKey = null
                                    }
                                )
                            } else {
                                InlineCategoryHeader(
                                    title = category.label,
                                    itemCount = entries.size,
                                    isCustomOrdered = isCustomOrdered,
                                    primaryText = drawerPrimaryText,
                                    secondaryText = drawerSecondaryText,
                                    onStartSearch = { searchExpanded = true },
                                    onOpenPlayStore = { appRepository.openPlayStore() },
                                    onCreateFolder = { creatingFolderFor = category to emptyList() },
                                    onStartReorder = { requestReorder(category) },
                                    onResetAutoSort = { onResetCategoryAutoSort(category) },
                                    onOpenHiddenVault = onOpenHiddenVault,
                                    onOpenSettings = onOpenSettings
                                )
                            }
                        },
                        primaryText = drawerPrimaryText,
                        secondaryText = drawerSecondaryText,
                        onLaunchApp = onLaunchApp,
                        onAppActions = { app -> openAppActions(app, null) },
                        onOpenFolder = { folder -> openFolderId = folder.id },
                        onFolderActions = { folder -> actionFolder = folder },
                        onTapEntryInReorder = { key ->
                            val current = selectedMoveKey
                            when {
                                current == null -> selectedMoveKey = key
                                current == key -> selectedMoveKey = null
                                else -> {
                                    onReorderCategoryEntry(category, current, key)
                                    selectedMoveKey = null
                                }
                            }
                        }
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 10.dp)
        ) {
            CategoryTabs(
                pagerState = pagerState,
                surfaceStyle = surfaceStyle,
                onSelectCategory = { category ->
                    focusManager.clearFocus()
                    searchExpanded = false
                    if (uiState.searchQuery.isNotEmpty()) onSearchQueryChange("")
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            page = category.ordinal,
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMedium,
                                dampingRatio = Spring.DampingRatioNoBouncy
                            )
                        )
                    }
                }
            )
        }
    }

    // Unified App Action Dialog
    actionApp?.let { (app, folderId) ->
        val packageName = app.packageName
        AppActionDialog(
            app = app,
            appRepository = appRepository,
            settings = uiState.settings,
            onDismiss = { actionApp = null },
            onLaunchShortcut = onLaunchShortcut,
            onAddShortcutToHome = onAddShortcutToHome,
            onAddAppToHome = { onAddAppToHome(app) },
            onMoveCategory = { category -> onMoveCategory(packageName, category) },
            onAddToFolder = if (folderId == null) {
                { pickingFolderForApp = app }
            } else {
                null
            },
            onRemoveFromFolder = if (folderId != null) {
                { onRemoveAppFromFolder(folderId, packageName) }
            } else {
                null
            },
            onMoveIcon = if (folderId == null && !searching) {
                { requestReorder(app.category, app.packageName) }
            } else {
                null
            },
            onPinToDock = { page -> onPinToDock(packageName, page) },
            onRequestHideApp = { onRequestHideApp(app) },
            onOpenAppInfo = { onOpenAppInfo(packageName) },
            onRequestUninstall = { onRequestUninstall(packageName) }
        )
    }

    // Open Folder Dialog
    openFolderId?.let { folderId ->
        val folder = uiState.drawerFolders.firstOrNull { it.id == folderId }
        if (folder == null) {
            openFolderId = null
        } else {
            val hiddenSet = remember(uiState.hiddenApps) { uiState.hiddenApps.map { it.packageName }.toSet() }
            val apps = remember(folder.packageNames, uiState.allApps, hiddenSet) {
                val byPkg = uiState.allApps.associateBy { it.packageName }
                folder.packageNames.filterNot { it in hiddenSet }.mapNotNull { byPkg[it] }
            }
            FolderOpenDialog(
                folder = folder,
                apps = apps,
                appRepository = appRepository,
                settings = uiState.settings,
                onDismiss = { openFolderId = null },
                onLaunchApp = onLaunchApp,
                onAppActions = { app -> openAppActions(app, folder.id) },
                onRenameFolder = { renamingFolder = folder },
                onAddApps = { addingAppsFolderId = folder.id },
                onDeleteFolder = {
                    openFolderId = null
                    onDeleteFolder(folder.id)
                }
            )
        }
    }

    // Long-press Folder Actions Dialog
    actionFolder?.let { folder ->
        val folderCategory = AppCategory.fromId(folder.categoryId) ?: categories[pagerState.currentPage]
        FolderActionsDialog(
            folder = folder,
            onDismiss = { actionFolder = null },
            onRename = { renamingFolder = folder },
            onAddApps = { addingAppsFolderId = folder.id },
            onMoveIcon = { requestReorder(folderCategory, folder.orderKey) },
            onDelete = { onDeleteFolder(folder.id) }
        )
    }

    // Create Folder Dialog
    creatingFolderFor?.let { (category, initialPackages) ->
        FolderNameDialog(
            title = "Create folder",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { creatingFolderFor = null },
            onConfirm = { name ->
                creatingFolderFor = null
                onCreateFolder(name, category, initialPackages)
            }
        )
    }

    // Rename Folder Dialog
    renamingFolder?.let { folder ->
        FolderNameDialog(
            title = "Rename folder",
            initialName = folder.name,
            confirmLabel = "Save",
            onDismiss = { renamingFolder = null },
            onConfirm = { name ->
                renamingFolder = null
                onRenameFolder(folder.id, name)
            }
        )
    }

    // Pick Folder for App Dialog
    pickingFolderForApp?.let { app ->
        val categoryFolders = remember(uiState.drawerFolders, app.category) {
            uiState.drawerFolders.filter { it.categoryId == app.category.id }
        }
        PickFolderForAppDialog(
            app = app,
            folders = categoryFolders,
            onDismiss = { pickingFolderForApp = null },
            onPickFolder = { folder -> onAddAppToFolder(folder.id, app.packageName) },
            onCreateNewFolder = { creatingFolderFor = app.category to listOf(app.packageName) }
        )
    }

    // Add Apps to Folder Dialog
    addingAppsFolderId?.let { folderId ->
        val folder = uiState.drawerFolders.firstOrNull { it.id == folderId }
        if (folder == null) {
            addingAppsFolderId = null
        } else {
            val category = AppCategory.fromId(folder.categoryId) ?: categories[pagerState.currentPage]
            val candidateApps = remember(uiState.visibleAppsByCategory, category) {
                uiState.visibleAppsByCategory[category].orEmpty()
            }
            AddAppsToFolderDialog(
                folder = folder,
                candidateApps = candidateApps,
                appRepository = appRepository,
                settings = uiState.settings,
                onDismiss = { addingAppsFolderId = null },
                onToggleApp = { pkg, currentlyInFolder ->
                    if (currentlyInFolder) onRemoveAppFromFolder(folder.id, pkg)
                    else onAddAppToFolder(folder.id, pkg)
                }
            )
        }
    }

    // Smart Launcher-style Custom Sort Protection Dialog
    pendingSortProtection?.let { (category, preselectKey) ->
        CustomSortProtectionDialog(
            category = category,
            onDismiss = { pendingSortProtection = null },
            onConfirmCustomOrder = {
                pendingSortProtection = null
                onEnableCustomOrder(category)
                reorderingCategory = category
                selectedMoveKey = preselectKey
            }
        )
    }
}

@Composable
private fun ReorderBanner(
    hasSelection: Boolean,
    primaryText: Color,
    secondaryText: Color,
    onAutoSort: () -> Unit,
    onDone: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 4.dp, end = 2.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Custom order",
                color = primaryText,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (hasSelection) "Tap destination slot" else "Tap an icon to move it",
                color = secondaryText,
                style = MaterialTheme.typography.labelMedium
            )
        }
        TextButton(onClick = onAutoSort) {
            Text("Auto A–Z")
        }
        TextButton(onClick = onDone) {
            Text("Done")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InlineCategoryHeader(
    title: String,
    itemCount: Int,
    isCustomOrdered: Boolean,
    primaryText: Color,
    secondaryText: Color,
    onStartSearch: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onCreateFolder: () -> Unit,
    onStartReorder: () -> Unit,
    onResetAutoSort: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, top = 6.dp, end = 2.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = onOpenHiddenVault
                )
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(title, color = primaryText, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = buildString {
                    append(if (itemCount == 1) "1 item" else "$itemCount items")
                    if (isCustomOrdered) append(" · Custom order")
                },
                style = MaterialTheme.typography.labelMedium,
                color = secondaryText
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onStartSearch,
                    onLongClick = onOpenHiddenVault
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = "Search apps",
                tint = secondaryText
            )
        }
        IconButton(onClick = onOpenPlayStore) {
            Icon(
                Icons.Outlined.Shop,
                contentDescription = "Play Store",
                tint = secondaryText
            )
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = secondaryText
                )
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text("Create folder") },
                    onClick = {
                        menuExpanded = false
                        onCreateFolder()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Reorder icons") },
                    onClick = {
                        menuExpanded = false
                        onStartReorder()
                    }
                )
                if (isCustomOrdered) {
                    DropdownMenuItem(
                        text = { Text("Auto-sort (A–Z)") },
                        onClick = {
                            menuExpanded = false
                            onResetAutoSort()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Hidden apps") },
                    onClick = {
                        menuExpanded = false
                        onOpenHiddenVault()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Launcher settings") },
                    onClick = {
                        menuExpanded = false
                        onOpenSettings()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InlineSearchHeader(
    query: String,
    surfaceStyle: SurfaceStyle,
    primaryText: Color,
    secondaryText: Color,
    focusOnOpen: Boolean,
    onQueryChange: (String) -> Unit,
    onFocusRequestHandled: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onCloseSearch: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val accent = if (surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE) {
        MaterialTheme.colorScheme.primary
    } else {
        GlassColors.AccentSoft
    }
    LaunchedEffect(focusOnOpen) {
        if (focusOnOpen) {
            focusRequester.requestFocus()
            keyboard?.show()
            onFocusRequestHandled()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .launcherSurface(style = surfaceStyle, shape = CircleShape, glassAlpha = 0.78f, tint = GlassColors.SurfaceElevated),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .combinedClickable(
                    role = Role.Button,
                    onClick = { focusRequester.requestFocus() },
                    onLongClick = onOpenHiddenVault
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = "Search",
                modifier = Modifier.size(18.dp),
                tint = accent
            )
        }
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester)
                .semantics { contentDescription = "Search apps" },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = primaryText),
            cursorBrush = SolidColor(accent),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(end = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search apps...",
                            color = secondaryText,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    innerTextField()
                }
            }
        )
        IconButton(onClick = onCloseSearch) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Close search",
                modifier = Modifier.size(18.dp),
                tint = secondaryText
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerGrid(
    entries: List<DrawerGridEntry>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    stackFromBottom: Boolean,
    bottomRightFlow: Boolean,
    isReordering: Boolean,
    selectedMoveKey: String?,
    emptyHint: String,
    header: @Composable () -> Unit,
    primaryText: Color,
    secondaryText: Color,
    onLaunchApp: (AppInfo) -> Unit,
    onAppActions: (AppInfo) -> Unit,
    onOpenFolder: (DrawerFolder) -> Unit,
    onFolderActions: (DrawerFolder) -> Unit,
    onTapEntryInReorder: (String) -> Unit
) {
    val gridState = rememberLazyGridState()
    val useShadow = settings.surfaceStyle != SurfaceStyle.MATERIAL_EXPRESSIVE
    val originalDirection = LocalLayoutDirection.current
    val gridDirection = if (bottomRightFlow) LayoutDirection.Rtl else originalDirection
    val scheme = MaterialTheme.colorScheme

    CompositionLocalProvider(LocalLayoutDirection provides gridDirection) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(settings.drawerColumns.coerceIn(4, 6)),
            reverseLayout = bottomRightFlow,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = if (bottomRightFlow) {
                Arrangement.spacedBy(10.dp, Alignment.Bottom)
            } else if (stackFromBottom) {
                Arrangement.spacedBy(10.dp, Alignment.Bottom)
            } else {
                Arrangement.spacedBy(10.dp, Alignment.Top)
            }
        ) {
            if (!bottomRightFlow) {
                item(key = "drawer_inline_header", span = { GridItemSpan(maxLineSpan) }) {
                    CompositionLocalProvider(LocalLayoutDirection provides originalDirection) {
                        header()
                    }
                }
            }

            if (entries.isEmpty()) {
                item(key = "drawer_empty_hint", span = { GridItemSpan(maxLineSpan) }) {
                    CompositionLocalProvider(LocalLayoutDirection provides originalDirection) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = emptyHint,
                                color = secondaryText,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(entries, key = { it.orderKey }) { entry ->
                    val isSelected = isReordering && selectedMoveKey == entry.orderKey
                    val tileHighlight = when {
                        isSelected -> Modifier
                            .background(scheme.primary.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                            .border(1.5.dp, scheme.primary, RoundedCornerShape(16.dp))
                        isReordering -> Modifier
                            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        else -> Modifier
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides originalDirection) {
                        when (entry) {
                            is DrawerGridEntry.AppEntry -> {
                                val app = entry.app
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(tileHighlight)
                                        .combinedClickable(
                                            role = Role.Button,
                                            onClick = {
                                                if (isReordering) onTapEntryInReorder(entry.orderKey)
                                                else onLaunchApp(app)
                                            },
                                            onLongClick = {
                                                if (isReordering) onTapEntryInReorder(entry.orderKey)
                                                else onAppActions(app)
                                            },
                                            onLongClickLabel = "App actions"
                                        )
                                        .semantics { contentDescription = app.label },
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 2.dp).clearAndSetSemantics {},
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AdaptiveAppIcon(app, appRepository, settings.iconAppearance, size = 50.dp)
                                        if (settings.showDrawerLabels) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = app.label,
                                                style = if (useShadow) {
                                                    MaterialTheme.typography.labelSmall.copy(
                                                        shadow = Shadow(Color.Black, Offset(0f, 1f), blurRadius = 2f)
                                                    )
                                                } else {
                                                    MaterialTheme.typography.labelSmall
                                                },
                                                color = primaryText,
                                                textAlign = TextAlign.Center,
                                                minLines = 2,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            is DrawerGridEntry.FolderEntry -> {
                                FolderTile(
                                    folder = entry.folder,
                                    apps = entry.apps,
                                    appRepository = appRepository,
                                    settings = settings,
                                    primaryText = primaryText,
                                    useShadow = useShadow,
                                    highlightModifier = tileHighlight,
                                    onClick = {
                                        if (isReordering) onTapEntryInReorder(entry.orderKey)
                                        else onOpenFolder(entry.folder)
                                    },
                                    onLongClick = {
                                        if (isReordering) onTapEntryInReorder(entry.orderKey)
                                        else onFolderActions(entry.folder)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (bottomRightFlow) {
                item(key = "drawer_inline_header", span = { GridItemSpan(maxLineSpan) }) {
                    CompositionLocalProvider(LocalLayoutDirection provides originalDirection) {
                        header()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(
    folder: DrawerFolder,
    apps: List<AppInfo>,
    appRepository: AppRepository,
    settings: LauncherSettings,
    primaryText: Color,
    useShadow: Boolean,
    highlightModifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val folderBg = when (settings.surfaceStyle) {
        SurfaceStyle.MATERIAL_EXPRESSIVE -> scheme.surfaceContainerHighest
        SurfaceStyle.FLAT -> Color(0xFF232836)
        SurfaceStyle.GLASS -> Color(0x66222A3E)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .then(highlightModifier)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = "Folder actions"
            )
            .semantics { contentDescription = "${folder.name} folder" },
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.padding(vertical = 2.dp).clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(folderBg)
                    .border(
                        width = 1.dp,
                        color = if (settings.surfaceStyle == SurfaceStyle.GLASS) {
                            Color.White.copy(alpha = 0.22f)
                        } else {
                            scheme.outlineVariant.copy(alpha = 0.35f)
                        },
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (row in 0 until 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (col in 0 until 2) {
                                val app = apps.getOrNull(row * 2 + col)
                                if (app != null) {
                                    AdaptiveAppIcon(
                                        app = app,
                                        appRepository = appRepository,
                                        appearance = settings.iconAppearance,
                                        size = 18.dp
                                    )
                                } else {
                                    Box(Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            if (settings.showDrawerLabels) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = folder.name,
                    style = if (useShadow) {
                        MaterialTheme.typography.labelSmall.copy(
                            shadow = Shadow(Color.Black, Offset(0f, 1f), blurRadius = 2f)
                        )
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = primaryText,
                    textAlign = TextAlign.Center,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CategoryTabs(
    pagerState: PagerState,
    surfaceStyle: SurfaceStyle,
    onSelectCategory: (AppCategory) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val categories = AppCategory.entries
    val pillShape = RoundedCornerShape(20.dp)
    val density = LocalDensity.current

    val indicatorModifier = when (surfaceStyle) {
        SurfaceStyle.MATERIAL_EXPRESSIVE ->
            Modifier.background(scheme.primaryContainer, pillShape)
        SurfaceStyle.FLAT ->
            Modifier.background(Color.White.copy(alpha = 0.14f), pillShape)
        SurfaceStyle.GLASS -> Modifier
            .background(GlassColors.AccentBlue.copy(alpha = 0.22f), pillShape)
            .border(1.dp, GlassColors.AccentBlue.copy(alpha = 0.45f), pillShape)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .launcherSurface(
                style = surfaceStyle,
                shape = RoundedCornerShape(24.dp),
                glassAlpha = 0.78f,
                tint = GlassColors.SurfaceElevated
            )
            .padding(4.dp)
    ) {
        val tabCount = categories.size
        val tabWidth = maxWidth / tabCount
        val tabWidthPx = with(density) { tabWidth.toPx() }
        val activePage = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (tabCount - 1).toFloat())
        val visualSelectedIndex = activePage.roundToInt().coerceIn(0, tabCount - 1)

        // Single live-tracked sliding pill indicator (zero lag during swipes)
        Box(
            modifier = Modifier
                .width(tabWidth)
                .height(48.dp)
                .graphicsLayer { translationX = activePage * tabWidthPx }
                .then(indicatorModifier)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
        ) {
            categories.forEachIndexed { index, category ->
                val selected = visualSelectedIndex == index
                val color = when {
                    surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE && selected -> scheme.onPrimaryContainer
                    surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE -> scheme.onSurfaceVariant
                    selected -> GlassColors.AccentSoft
                    else -> GlassColors.TextSecondary
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(pillShape)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelectCategory(category) }
                        )
                        .semantics { contentDescription = category.label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(category.icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = color)
                    Text(
                        text = category.shortLabel,
                        color = color,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }
        }
    }
}

private val AppCategory.icon: ImageVector
    get() = when (this) {
        AppCategory.COMMUNICATION -> Icons.Rounded.Call
        AppCategory.INTERNET -> Icons.Rounded.Public
        AppCategory.GAMES -> Icons.Rounded.SportsEsports
        AppCategory.MEDIA -> Icons.Rounded.PlayCircle
        AppCategory.UTILITIES -> Icons.Rounded.Build
        AppCategory.SETTINGS -> Icons.Rounded.Settings
    }
