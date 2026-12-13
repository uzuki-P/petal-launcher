package dev.uzukip.launcher.ui.drawer

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.zIndex
import androidx.compose.material.icons.outlined.Home
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.tween
import dev.uzukip.launcher.model.DragSource
import dev.uzukip.launcher.model.DropTarget
import dev.uzukip.launcher.ui.home.DragLayer
import dev.uzukip.launcher.ui.home.DragPayload
import kotlinx.coroutines.delay
import dev.uzukip.launcher.ui.home.DrawerReorderPreview
import dev.uzukip.launcher.ui.home.HomeDragController
import dev.uzukip.launcher.ui.home.drawerHandOffZone
import dev.uzukip.launcher.ui.home.dropHoverHighlight
import dev.uzukip.launcher.ui.home.homeDragSource
import dev.uzukip.launcher.ui.home.homeDropTarget
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shop
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.toSize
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
import androidx.compose.ui.unit.sp
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.CategoryBarPosition
import dev.uzukip.launcher.model.CustomIconOverride
import dev.uzukip.launcher.model.DrawerCategory
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.DrawerGridEntry
import dev.uzukip.launcher.model.FolderBackgroundMode
import dev.uzukip.launcher.model.FolderPreviewStyle
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SurfaceStyle
import dev.uzukip.launcher.platform.NotificationBadgeStore
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.computeSearchResults
import dev.uzukip.launcher.ui.components.AppActionDialog
import dev.uzukip.launcher.ui.components.verticalScrollEdgeShadows
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.icons.LauncherIconGlyphs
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
    onSelectCategoryId: (String) -> Unit = { id -> AppCategory.fromId(id)?.let(onSelectCategory) },
    onSearchQueryChange: (String) -> Unit,
    onClearSearchFocusRequest: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onAddAppToHome: (AppInfo) -> Unit,
    onAddShortcutToHome: (AppShortcutItem) -> Unit,
    onMoveCategory: (packageName: String, category: AppCategory) -> Unit,
    onMoveCategoryId: (packageName: String, categoryId: String) -> Unit = { pkg, id ->
        AppCategory.fromId(id)?.let { onMoveCategory(pkg, it) }
    },
    onRenameApp: (packageName: String, newLabel: String?) -> Unit = { _, _ -> },
    onEditAppIcon: (packageName: String, override: CustomIconOverride?) -> Unit = { _, _ -> },
    onPinToDock: (packageName: String, pageIndex: Int) -> Unit,
    onRequestHideApp: (AppInfo) -> Unit,
    onOpenAppInfo: (packageName: String) -> Unit,
    onRequestUninstall: (packageName: String) -> Unit,
    onCreateFolder: (name: String, category: AppCategory, initialPackages: List<String>) -> Unit,
    onCreateFolderInCategory: (name: String, categoryId: String, initialPackages: List<String>) -> Unit = { name, id, pkgs ->
        onCreateFolder(name, AppCategory.fromId(id) ?: AppCategory.UTILITIES, pkgs)
    },
    onRenameFolder: (folderId: String, newName: String) -> Unit,
    onSetFolderColor: (folderId: String, colorArgb: Long?) -> Unit = { _, _ -> },
    onDeleteFolder: (folderId: String) -> Unit,
    onAddAppToFolder: (folderId: String, packageName: String) -> Unit,
    onRemoveAppFromFolder: (folderId: String, packageName: String) -> Unit,
    onReorderFolderApp: (folderId: String, fromPackage: String, toPackage: String) -> Unit,
    onSortFolderApps: (folderId: String, descending: Boolean) -> Unit,
    onEnableCustomOrder: (AppCategory) -> Unit,
    onEnableCustomOrderById: (String) -> Unit = { id -> AppCategory.fromId(id)?.let(onEnableCustomOrder) },
    onReorderCategoryEntry: (AppCategory, fromKey: String, toKey: String) -> Unit,
    onReorderCategoryEntryById: (String, fromKey: String, toKey: String) -> Unit = { id, from, to ->
        AppCategory.fromId(id)?.let { onReorderCategoryEntry(it, from, to) }
    },
    onResetCategoryAutoSort: (AppCategory) -> Unit,
    onResetCategoryAutoSortById: (String) -> Unit = { id -> AppCategory.fromId(id)?.let(onResetCategoryAutoSort) },
    onAddCustomCategory: (label: String, iconKey: String) -> Unit = { _, _ -> },
    onRenameCategory: (categoryId: String, newLabel: String) -> Unit = { _, _ -> },
    onSetCategoryIcon: (categoryId: String, iconKey: String) -> Unit = { _, _ -> },
    onHideCategory: (categoryId: String) -> Unit = {},
    onRemoveCustomCategory: (categoryId: String) -> Unit = {},
    onOpenHiddenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onHapticFeedback: () -> Unit,
    // Lambdas so continuous open/close progress is read in the draw/layer phase, not composition.
    scrimAlphaMultiplier: () -> Float = { 1f },
    contentAlpha: () -> Float = { 1f },
    contentTranslationY: () -> Float = { 0f },
    contentScale: Float = 1f,
    modifier: Modifier = Modifier,
    dragController: HomeDragController? = null
) {
    val showCategoryBar = uiState.settings.showCategoryBar
    val barPosition = uiState.settings.categoryBarPosition
    val showCategoryLabels = uiState.settings.showCategoryLabels
    val categories = uiState.settings.visibleDrawerCategories
    val wrapSwipe = uiState.settings.wrapCategorySwipe && categories.size > 1
    val initialCategoryIndex = categories.indexOfFirst { it.id == uiState.selectedCategoryId }.coerceAtLeast(0)
    val pageCount = if (wrapSwipe) categories.size * 1000 else categories.size
    val initialPage = if (wrapSwipe) {
        val midBase = (pageCount / 2) - ((pageCount / 2) % categories.size)
        midBase + initialCategoryIndex
    } else {
        initialCategoryIndex
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { pageCount }
    fun categoryIndexForPage(page: Int): Int {
        if (categories.isEmpty()) return 0
        val mod = page % categories.size
        return if (mod < 0) mod + categories.size else mod
    }
    val coroutineScope = rememberCoroutineScope()
    var searchExpanded by remember { mutableStateOf(uiState.focusSearchOnOpen || uiState.searchQuery.isNotBlank()) }
    val searching = searchExpanded || uiState.searchQuery.isNotBlank()
    // Memoized so unrelated recompositions (drag frames, dialogs, badges) never re-filter or re-sort.
    val searchResultEntries: List<DrawerGridEntry> = remember(
        uiState.searchQuery,
        uiState.allApps,
        uiState.hiddenApps,
        uiState.settings
    ) {
        if (uiState.searchQuery.isBlank()) {
            emptyList()
        } else {
            computeSearchResults(
                query = uiState.searchQuery,
                allApps = uiState.allApps,
                hiddenApps = uiState.hiddenApps,
                categories = uiState.settings.allDrawerCategories
            ).map { DrawerGridEntry.AppEntry(it) }
        }
    }
    val focusManager = LocalFocusManager.current
    val selectCategoryId by rememberUpdatedState(onSelectCategoryId)
    val closeDrawer by rememberUpdatedState(onClose)

    // Dialog & reorder states
    var actionApp by remember { mutableStateOf<Pair<AppInfo, String?>?>(null) } // (app, folderIdOrNull)
    var openFolderId by remember { mutableStateOf<String?>(null) }
    val folderHeaderAnchor = remember { FolderHeaderAnchorHolder() }
    var folderReorderPackage by remember { mutableStateOf<String?>(null) }
    var actionFolder by remember { mutableStateOf<DrawerFolder?>(null) }
    var creatingFolderFor by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
    var renamingFolder by remember { mutableStateOf<DrawerFolder?>(null) }
    var coloringFolder by remember { mutableStateOf<DrawerFolder?>(null) }
    var addingAppsFolderId by remember { mutableStateOf<String?>(null) }
    var pickingFolderForApp by remember { mutableStateOf<AppInfo?>(null) }

    // Category management dialogs
    var contextCategory by remember { mutableStateOf<DrawerCategory?>(null) }
    var addingCustomCategory by remember { mutableStateOf(false) }
    var renamingCategory by remember { mutableStateOf<DrawerCategory?>(null) }
    var editingCategoryIcon by remember { mutableStateOf<DrawerCategory?>(null) }

    // Smart Launcher-style custom reorder mode + sort-protection prompt
    var reorderingCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedMoveKey by remember { mutableStateOf<String?>(null) }
    var pendingSortProtection by remember { mutableStateOf<Pair<DrawerCategory, String?>?>(null) }

    fun requestReorder(category: DrawerCategory, preselectKey: String? = null) {
        if (category.id in uiState.customOrderedCategoryIds) {
            reorderingCategoryId = category.id
            selectedMoveKey = preselectKey
        } else {
            pendingSortProtection = category to preselectKey
        }
    }

    val openAppActions: (AppInfo, String?) -> Unit = { app, folderId ->
        onHapticFeedback()
        focusManager.clearFocus()
        actionApp = app to folderId
    }
    // Used from drag-aware tiles, which already gave haptic feedback when the long press fired.
    val openAppActionsQuiet: (AppInfo, String?) -> Unit = { app, folderId ->
        focusManager.clearFocus()
        actionApp = app to folderId
    }

    // Reorder by drag in a category that is still auto-sorted waits for the protection prompt.
    var pendingDragReorder by remember { mutableStateOf<Triple<DrawerCategory, String, String>?>(null) }
    if (dragController != null) {
        val latestAddToFolder by rememberUpdatedState(onAddAppToFolder)
        val latestReorder by rememberUpdatedState(onReorderCategoryEntryById)
        val customOrdered by rememberUpdatedState(uiState.customOrderedCategoryIds)
        val allCategories by rememberUpdatedState(uiState.settings.allDrawerCategories)
        SideEffect {
            dragController.onDrawerDrop = { payload, target ->
                when (target) {
                    is DropTarget.DrawerFolder -> (payload.source as? DragSource.DrawerApp)?.let {
                        latestAddToFolder(target.folderId, it.packageName)
                    }
                    is DropTarget.DrawerEntry -> {
                        val fromKey = when (val source = payload.source) {
                            is DragSource.DrawerApp -> source.orderKey
                            is DragSource.DrawerFolder -> source.orderKey
                            else -> null
                        }
                        if (fromKey != null && fromKey != target.orderKey) {
                            if (target.categoryId in customOrdered) {
                                latestReorder(target.categoryId, fromKey, target.orderKey)
                            } else {
                                allCategories.firstOrNull { it.id == target.categoryId }?.let { cat ->
                                    pendingDragReorder = Triple(cat, fromKey, target.orderKey)
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    LaunchedEffect(uiState.focusSearchOnOpen) {
        if (uiState.focusSearchOnOpen) {
            searchExpanded = true
        }
    }

    // Sync settled page -> ViewModel without restarting on uiState.selectedCategoryId changes (zero swipe lag!)
    LaunchedEffect(pagerState, categories, showCategoryBar, wrapSwipe) {
        if (!showCategoryBar || categories.isEmpty()) return@LaunchedEffect
        snapshotFlow { pagerState.settledPage }.collect { page ->
            val cat = categories[categoryIndexForPage(page)]
            if (reorderingCategoryId != null && reorderingCategoryId != cat.id) {
                reorderingCategoryId = null
                selectedMoveKey = null
            }
            selectCategoryId(cat.id)
        }
    }

    val density = LocalDensity.current
    val closePullThresholdPx = with(density) { 64.dp.toPx() }
    val instantClosePullPx = with(density) { 128.dp.toPx() }
    var pullDownPx by remember { mutableFloatStateOf(0f) }
    val animatedPullOffsetState = animateFloatAsState(
        targetValue = (pullDownPx * 0.45f).coerceIn(0f, 160f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "drawerPullDown"
    )
    var closedByPull by remember { mutableStateOf(false) }
    var listScrolledInGesture by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.activeOverlay) {
        if (uiState.activeOverlay == LauncherOverlay.DRAWER) {
            closedByPull = false
            pullDownPx = 0f
            listScrolledInGesture = false
        } else {
            // Reset transient drawer state when closed while keeping the drawer composed and warm.
            searchExpanded = false
            actionApp = null
            openFolderId = null
            folderReorderPackage = null
            actionFolder = null
            creatingFolderFor = null
            renamingFolder = null
            coloringFolder = null
            addingAppsFolderId = null
            pickingFolderForApp = null
            contextCategory = null
            addingCustomCategory = false
            renamingCategory = null
            editingCategoryIcon = null
            reorderingCategoryId = null
            selectedMoveKey = null
            pendingSortProtection = null
            focusManager.clearFocus()
        }
    }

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
                if (source == NestedScrollSource.UserInput) {
                    if (consumed.y != 0f) {
                        // User scrolled the app list during this gesture; stop at top instead of closing.
                        listScrolledInGesture = true
                        pullDownPx = 0f
                        return Offset.Zero
                    }
                    if (!listScrolledInGesture && available.y > 0f && !closedByPull) {
                        pullDownPx += available.y
                        if (pullDownPx >= instantClosePullPx) {
                            closedByPull = true
                            pullDownPx = 0f
                            closeDrawer()
                        }
                        return Offset(0f, available.y)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!listScrolledInGesture && !closedByPull &&
                    (pullDownPx >= closePullThresholdPx || (pullDownPx > 8f && available.y > 600f))
                ) {
                    closedByPull = true
                    pullDownPx = 0f
                    listScrolledInGesture = false
                    closeDrawer()
                    return available
                }
                pullDownPx = 0f
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val scrolledDuringThisGesture = listScrolledInGesture || consumed.y != 0f
                listScrolledInGesture = false
                if (!scrolledDuringThisGesture && !closedByPull && available.y > 900f) {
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
    val isAmoledActive = uiState.settings.isDark(isSystemInDarkTheme()) && uiState.settings.amoledBlack
    val drawerScrimColor = if (isAmoledActive) {
        Color.Black
    } else {
        when (surfaceStyle) {
            SurfaceStyle.GLASS -> Color(0xC80D111C)
            SurfaceStyle.FLAT -> Color(0xF50E1118)
            SurfaceStyle.MATERIAL_EXPRESSIVE -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        }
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

    val onJumpToCategory: (DrawerCategory) -> Unit = { category ->
        focusManager.clearFocus()
        searchExpanded = false
        if (uiState.searchQuery.isNotEmpty()) onSearchQueryChange("")
        val targetCategoryIdx = categories.indexOfFirst { it.id == category.id }.coerceAtLeast(0)
        val targetPage = if (wrapSwipe) {
            val currentIdx = categoryIndexForPage(pagerState.currentPage)
            val n = categories.size
            var delta = targetCategoryIdx - currentIdx
            if (delta > n / 2) delta -= n
            if (delta < -n / 2) delta += n
            (pagerState.currentPage + delta).coerceIn(0, pageCount - 1)
        } else {
            targetCategoryIdx
        }
        coroutineScope.launch {
            pagerState.animateScrollToPage(
                page = targetPage,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMedium,
                    dampingRatio = Spring.DampingRatioNoBouncy
                )
            )
        }
    }

    val drawerContent: @Composable (Modifier) -> Unit = { contentModifier ->
        Box(contentModifier) {
            if (searching) {
                val resultsToShow = if (uiState.searchQuery.isNotBlank()) {
                    searchResultEntries
                } else if (showCategoryBar) {
                    val activeCategory = categories[categoryIndexForPage(pagerState.currentPage)]
                    uiState.drawerEntriesByCategoryId[activeCategory.id].orEmpty()
                } else {
                    uiState.allDrawerEntries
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
                    onAppActions = { app -> openAppActionsQuiet(app, null) },
                    onOpenFolder = { folder -> openFolderId = folder.id },
                    onFolderActions = { folder -> actionFolder = folder },
                    onTapEntryInReorder = {},
                    dragController = dragController,
                    dragCategoryId = null,
                    onHaptic = onHapticFeedback
                )
            } else if (!showCategoryBar) {
                DrawerGrid(
                    entries = uiState.allDrawerEntries,
                    appRepository = appRepository,
                    settings = uiState.settings,
                    stackFromBottom = uiState.settings.stackFromBottom,
                    bottomRightFlow = uiState.settings.bottomRightIconFlow,
                    isReordering = false,
                    selectedMoveKey = null,
                    emptyHint = "No apps found.",
                    header = {
                        InlineCategoryHeader(
                            title = "All Apps",
                            itemCount = uiState.allDrawerEntries.size,
                            isCustomOrdered = false,
                            showPlayStoreIcon = uiState.settings.showPlayStoreIcon,
                            primaryText = drawerPrimaryText,
                            secondaryText = drawerSecondaryText,
                            onStartSearch = { searchExpanded = true },
                            onOpenPlayStore = { appRepository.openPlayStore() },
                            onCreateFolder = null,
                            onStartReorder = null,
                            onResetAutoSort = {},
                            onOpenHiddenVault = onOpenHiddenVault,
                            onOpenSettings = onOpenSettings,
                            anchorHolder = folderHeaderAnchor
                        )
                    },
                    primaryText = drawerPrimaryText,
                    secondaryText = drawerSecondaryText,
                    onLaunchApp = onLaunchApp,
                    onAppActions = { app -> openAppActionsQuiet(app, null) },
                    onOpenFolder = { folder -> openFolderId = folder.id },
                    onFolderActions = { folder -> actionFolder = folder },
                    onTapEntryInReorder = {},
                    dragController = dragController,
                    dragCategoryId = null,
                    onHaptic = onHapticFeedback
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val category = categories[categoryIndexForPage(page)]
                    val entries = uiState.drawerEntriesByCategoryId[category.id].orEmpty()
                    val isReorderingThis = reorderingCategoryId == category.id
                    val isCustomOrdered = category.id in uiState.customOrderedCategoryIds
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
                            if (barPosition != CategoryBarPosition.BOTTOM) {
                                if (isReorderingThis) {
                                    ReorderBanner(
                                        hasSelection = selectedMoveKey != null,
                                        primaryText = drawerPrimaryText,
                                        secondaryText = drawerSecondaryText,
                                        onAutoSort = {
                                            reorderingCategoryId = null
                                            selectedMoveKey = null
                                            onResetCategoryAutoSortById(category.id)
                                        },
                                        onDone = {
                                            reorderingCategoryId = null
                                            selectedMoveKey = null
                                        }
                                    )
                                } else {
                                    InlineCategoryHeader(
                                        title = category.label,
                                        itemCount = entries.size,
                                        isCustomOrdered = isCustomOrdered,
                                        showPlayStoreIcon = uiState.settings.showPlayStoreIcon,
                                        primaryText = drawerPrimaryText,
                                        secondaryText = drawerSecondaryText,
                                        onStartSearch = { searchExpanded = true },
                                        onOpenPlayStore = { appRepository.openPlayStore() },
                                        onCreateFolder = { creatingFolderFor = category.id to emptyList() },
                                        onStartReorder = { requestReorder(category) },
                                        onResetAutoSort = { onResetCategoryAutoSortById(category.id) },
                                        onOpenHiddenVault = onOpenHiddenVault,
                                        onOpenSettings = onOpenSettings,
                                        anchorHolder = folderHeaderAnchor
                                    )
                                }
                            }
                        },
                        primaryText = drawerPrimaryText,
                        secondaryText = drawerSecondaryText,
                        onLaunchApp = onLaunchApp,
                        onAppActions = { app -> openAppActionsQuiet(app, null) },
                        onOpenFolder = { folder -> openFolderId = folder.id },
                        onFolderActions = { folder -> actionFolder = folder },
                        dragController = dragController,
                        dragCategoryId = category.id,
                        onHaptic = onHapticFeedback,
                        onTapEntryInReorder = { key ->
                            val current = selectedMoveKey
                            when {
                                current == null -> selectedMoveKey = key
                                current == key -> selectedMoveKey = null
                                else -> {
                                    onReorderCategoryEntryById(category.id, current, key)
                                    selectedMoveKey = null
                                }
                            }
                        }
                    )
                }
            }
        }
    }


    Box(modifier = modifier.fillMaxSize()) {
        if (dragController != null) {
            DrawerHandOffStrip(
                controller = dragController,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(3f)
            )
        }
        // Full-screen scrim fades smoothly edge-to-edge without any hard translating box border.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val pullFraction = (animatedPullOffsetState.value / 160f).coerceIn(0f, 1f)
                    val effectiveScrimAlpha =
                        (scrimAlphaMultiplier() * (1f - pullFraction * 0.45f)).coerceIn(0f, 1f)
                    drawRect(drawerScrimColor.copy(alpha = drawerScrimColor.alpha * effectiveScrimAlpha))
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha()
                    translationY = contentTranslationY() + animatedPullOffsetState.value
                    scaleX = contentScale
                    scaleY = contentScale
                }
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
        if (showCategoryBar && (barPosition == CategoryBarPosition.LEFT || barPosition == CategoryBarPosition.RIGHT)) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (barPosition == CategoryBarPosition.LEFT) {
                    CategorySideRail(
                        categories = categories,
                        pagerState = pagerState,
                        surfaceStyle = surfaceStyle,
                        showLabels = showCategoryLabels,
                        onSelectCategory = onJumpToCategory,
                        onLongPressCategory = { cat ->
                            onHapticFeedback()
                            contextCategory = cat
                        },
                        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
                    )
                }
                drawerContent(Modifier.weight(1f).fillMaxHeight())
                if (barPosition == CategoryBarPosition.RIGHT) {
                    CategorySideRail(
                        categories = categories,
                        pagerState = pagerState,
                        surfaceStyle = surfaceStyle,
                        showLabels = showCategoryLabels,
                        onSelectCategory = onJumpToCategory,
                        onLongPressCategory = { cat ->
                            onHapticFeedback()
                            contextCategory = cat
                        },
                        modifier = Modifier.padding(end = 8.dp, top = 8.dp, bottom = 8.dp)
                    )
                }
            }
        } else {
            drawerContent(Modifier.weight(1f).fillMaxWidth())
            if (showCategoryBar) {
                if (!searching && categories.isNotEmpty()) {
                    val activeCategory = categories[categoryIndexForPage(pagerState.currentPage)]
                    val activeEntries = uiState.drawerEntriesByCategoryId[activeCategory.id].orEmpty()
                    val isReorderingActive = reorderingCategoryId == activeCategory.id
                    val isCustomOrderedActive = activeCategory.id in uiState.customOrderedCategoryIds
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        if (isReorderingActive) {
                            ReorderBanner(
                                hasSelection = selectedMoveKey != null,
                                primaryText = drawerPrimaryText,
                                secondaryText = drawerSecondaryText,
                                onAutoSort = {
                                    reorderingCategoryId = null
                                    selectedMoveKey = null
                                    onResetCategoryAutoSortById(activeCategory.id)
                                },
                                onDone = {
                                    reorderingCategoryId = null
                                    selectedMoveKey = null
                                }
                            )
                        } else {
                            InlineCategoryHeader(
                                title = activeCategory.label,
                                itemCount = activeEntries.size,
                                isCustomOrdered = isCustomOrderedActive,
                                showPlayStoreIcon = uiState.settings.showPlayStoreIcon,
                                primaryText = drawerPrimaryText,
                                secondaryText = drawerSecondaryText,
                                onStartSearch = { searchExpanded = true },
                                onOpenPlayStore = { appRepository.openPlayStore() },
                                onCreateFolder = { creatingFolderFor = activeCategory.id to emptyList() },
                                onStartReorder = { requestReorder(activeCategory) },
                                onResetAutoSort = { onResetCategoryAutoSortById(activeCategory.id) },
                                onOpenHiddenVault = onOpenHiddenVault,
                                onOpenSettings = onOpenSettings,
                                anchorHolder = folderHeaderAnchor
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
                        categories = categories,
                        pagerState = pagerState,
                        surfaceStyle = surfaceStyle,
                        showLabels = showCategoryLabels,
                        onSelectCategory = onJumpToCategory,
                        onLongPressCategory = { cat ->
                            onHapticFeedback()
                            contextCategory = cat
                        }
                    )
                }
            }
        }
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
            onMoveCategoryId = { catId -> onMoveCategoryId(packageName, catId) },
            onRenameApp = { newLabel -> onRenameApp(packageName, newLabel) },
            onEditAppIcon = { override -> onEditAppIcon(packageName, override) },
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
            onMoveIcon = when {
                folderId != null -> {
                    { folderReorderPackage = packageName }
                }
                !searching && showCategoryBar -> {
                    {
                        val cat = categories.firstOrNull { it.id == app.categoryId }
                            ?: categories[categoryIndexForPage(pagerState.currentPage)]
                        requestReorder(cat, app.componentKey)
                    }
                }
                else -> null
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
                initialReorderPackage = folderReorderPackage,
                onConsumeInitialReorder = { folderReorderPackage = null },
                onDismiss = {
                    folderReorderPackage = null
                    openFolderId = null
                },
                onLaunchApp = onLaunchApp,
                onAppActions = { app -> openAppActions(app, folder.id) },
                onReorderApp = { fromPkg, toPkg -> onReorderFolderApp(folder.id, fromPkg, toPkg) },
                onSortApps = { descending -> onSortFolderApps(folder.id, descending) },
                onRenameFolder = { renamingFolder = folder },
                onAddApps = { addingAppsFolderId = folder.id },
                onDeleteFolder = {
                    folderReorderPackage = null
                    openFolderId = null
                    onDeleteFolder(folder.id)
                },
                onPickColor = { coloringFolder = folder },
                headerAnchor = folderHeaderAnchor.bounds
            )
        }
    }

    // Long-press Folder Actions Dialog
    actionFolder?.let { folder ->
        val folderCategory = categories.firstOrNull { it.id == folder.categoryId }
            ?: categories[categoryIndexForPage(pagerState.currentPage)]
        FolderActionsDialog(
            folder = folder,
            onDismiss = { actionFolder = null },
            onRename = { renamingFolder = folder },
            onAddApps = { addingAppsFolderId = folder.id },
            onMoveIcon = { requestReorder(folderCategory, folder.orderKey) },
            onDelete = { onDeleteFolder(folder.id) },
            onPickColor = { coloringFolder = folder }
        )
    }

    coloringFolder?.let { folder ->
        FolderColorPickerDialog(
            folderName = folder.name,
            currentColor = folder.customColor,
            onDismiss = { coloringFolder = null },
            onSelectColor = { argb -> onSetFolderColor(folder.id, argb) }
        )
    }

    // Create Folder Dialog
    creatingFolderFor?.let { (categoryId, initialPackages) ->
        FolderNameDialog(
            title = "Create folder",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { creatingFolderFor = null },
            onConfirm = { name ->
                creatingFolderFor = null
                onCreateFolderInCategory(name, categoryId, initialPackages)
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
        val categoryFolders = remember(uiState.drawerFolders, app.categoryId) {
            uiState.drawerFolders.filter { it.categoryId == app.categoryId }
        }
        PickFolderForAppDialog(
            app = app,
            folders = categoryFolders,
            onDismiss = { pickingFolderForApp = null },
            onPickFolder = { folder -> onAddAppToFolder(folder.id, app.packageName) },
            onCreateNewFolder = { creatingFolderFor = app.categoryId to listOf(app.packageName) }
        )
    }

    // Add Apps to Folder Dialog
    addingAppsFolderId?.let { folderId ->
        val folder = uiState.drawerFolders.firstOrNull { it.id == folderId }
        if (folder == null) {
            addingAppsFolderId = null
        } else {
            val hiddenSet = remember(uiState.hiddenApps) { uiState.hiddenApps.map { it.packageName }.toSet() }
            val candidateApps = remember(uiState.allApps, hiddenSet, folder.categoryId) {
                uiState.allApps
                    .filter { it.packageName !in hiddenSet && it.categoryId == folder.categoryId }
                    .sortedBy { it.label.lowercase() }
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

    pendingDragReorder?.let { (category, fromKey, toKey) ->
        CustomSortProtectionDialog(
            categoryLabel = category.label,
            onDismiss = {
                pendingDragReorder = null
                // Declined: the icons slide back to the sorted order.
                dragController?.drawerPreview = null
            },
            onConfirmCustomOrder = {
                pendingDragReorder = null
                // Saving the moved order also switches the category to custom order.
                onReorderCategoryEntryById(category.id, fromKey, toKey)
            }
        )
    }

    // Smart Launcher-style Custom Sort Protection Dialog
    pendingSortProtection?.let { (category, preselectKey) ->
        CustomSortProtectionDialog(
            categoryLabel = category.label,
            onDismiss = { pendingSortProtection = null },
            onConfirmCustomOrder = {
                pendingSortProtection = null
                onEnableCustomOrderById(category.id)
                reorderingCategoryId = category.id
                selectedMoveKey = preselectKey
            }
        )
    }

    // Category context menu (long-press any category tab)
    contextCategory?.let { cat ->
        CategoryContextSheet(
            category = cat,
            canHide = categories.size > 1,
            onDismiss = { contextCategory = null },
            onAddCategory = {
                contextCategory = null
                addingCustomCategory = true
            },
            onRename = {
                contextCategory = null
                renamingCategory = cat
            },
            onEditIcon = {
                contextCategory = null
                editingCategoryIcon = cat
            },
            onHide = {
                contextCategory = null
                onHideCategory(cat.id)
            },
            onDelete = if (cat.isCustom) {
                {
                    contextCategory = null
                    onRemoveCustomCategory(cat.id)
                }
            } else {
                null
            }
        )
    }

    if (addingCustomCategory) {
        AddCategoryDialog(
            onDismiss = { addingCustomCategory = false },
            onConfirm = { label, iconKey ->
                addingCustomCategory = false
                onAddCustomCategory(label, iconKey)
            }
        )
    }

    renamingCategory?.let { cat ->
        FolderNameDialog(
            title = "Rename category",
            initialName = cat.label,
            confirmLabel = "Save",
            onDismiss = { renamingCategory = null },
            onConfirm = { newLabel ->
                renamingCategory = null
                onRenameCategory(cat.id, newLabel)
            }
        )
    }

    editingCategoryIcon?.let { cat ->
        CategoryIconPickerDialog(
            categoryLabel = cat.label,
            currentIconKey = cat.iconKey,
            onDismiss = { editingCategoryIcon = null },
            onSelectIcon = { iconKey ->
                editingCategoryIcon = null
                onSetCategoryIcon(cat.id, iconKey)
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun InlineCategoryHeader(
    title: String,
    itemCount: Int,
    isCustomOrdered: Boolean,
    showPlayStoreIcon: Boolean,
    primaryText: Color,
    secondaryText: Color,
    onStartSearch: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onCreateFolder: (() -> Unit)?,
    onStartReorder: (() -> Unit)?,
    onResetAutoSort: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    anchorHolder: FolderHeaderAnchorHolder? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val anchorKey = remember { Any() }
    val screenWidthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    if (anchorHolder != null) {
        DisposableEffect(anchorHolder) {
            onDispose { anchorHolder.release(anchorKey) }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (anchorHolder != null) {
                    Modifier.onGloballyPositioned { coordinates ->
                        anchorHolder.report(
                            owner = anchorKey,
                            rect = Rect(coordinates.positionOnScreen(), coordinates.size.toSize()),
                            screenWidthPx = screenWidthPx
                        )
                    }
                } else {
                    Modifier
                }
            )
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
        if (showPlayStoreIcon) {
            IconButton(onClick = onOpenPlayStore) {
                Icon(
                    Icons.Outlined.Shop,
                    contentDescription = "Play Store",
                    tint = secondaryText
                )
            }
        }
        IconButton(onClick = { menuExpanded = true }) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = "More options",
                tint = secondaryText
            )
        }
    }

    if (menuExpanded) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { menuExpanded = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            ) {
                val actions = buildList {
                    if (onCreateFolder != null) {
                        add(Triple("Create folder", Icons.Outlined.CreateNewFolder, onCreateFolder))
                    }
                    if (onStartReorder != null) {
                        add(Triple("Reorder icons", Icons.Outlined.OpenWith, onStartReorder))
                    }
                    if (isCustomOrdered) {
                        add(Triple("Auto-sort (A-Z)", Icons.Rounded.SortByAlpha, onResetAutoSort))
                    }
                    add(Triple("Hidden apps", Icons.Outlined.VisibilityOff, onOpenHiddenVault))
                    add(Triple("Launcher settings", Icons.Rounded.Tune, onOpenSettings))
                }
                actions.forEach { (label, icon, action) ->
                    ListItem(
                        headlineContent = { Text(label) },
                        leadingContent = { Icon(icon, contentDescription = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable(role = Role.Button) {
                            menuExpanded = false
                            action()
                        }
                    )
                }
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
    onTapEntryInReorder: (String) -> Unit,
    dragController: HomeDragController? = null,
    /** Category of this page, for drag-to-reorder; null where reordering does not apply. */
    dragCategoryId: String? = null,
    onHaptic: () -> Unit = {}
) {
    val gridState = rememberLazyGridState()
    val badgeCounts = if (settings.showNotificationBadges) {
        NotificationBadgeStore.countsByPackage.collectAsState().value
    } else {
        emptyMap()
    }
    val nowMs = remember(entries, settings.highlightNewApps) {
        if (settings.highlightNewApps) System.currentTimeMillis() else 0L
    }
    val useShadow = settings.surfaceStyle != SurfaceStyle.MATERIAL_EXPRESSIVE
    val originalDirection = LocalLayoutDirection.current
    val gridDirection = if (bottomRightFlow) LayoutDirection.Rtl else originalDirection
    val scheme = MaterialTheme.colorScheme
    val iconSize = settings.drawerIconSizeDp.coerceIn(40, 64).dp
    val labelFontSize = settings.drawerLabelSizeSp.coerceIn(10, 16).sp
    val labelLines = if (settings.drawerTwoLineLabels) 2 else 1

    // Drag-to-reorder: show the previewed order while an entry is dragged within this category.
    val preview = dragController?.drawerPreview?.takeIf { dragCategoryId != null && it.categoryId == dragCategoryId }
    val shownEntries = remember(entries, preview) {
        if (preview == null) {
            entries
        } else {
            val byKey = entries.associateBy { it.orderKey }
            val ordered = preview.keys.mapNotNull { byKey[it] }
            if (ordered.size == entries.size) ordered else entries
        }
    }
    if (dragController != null && dragCategoryId != null) {
        val hoverKey = dragController.hoverKey
        val hoverTarget = dragController.hoverTarget
        LaunchedEffect(hoverKey) {
            val over = hoverTarget as? DropTarget.DrawerEntry ?: return@LaunchedEffect
            if (over.categoryId != dragCategoryId) return@LaunchedEffect
            val movingKey = when (val source = dragController.payload?.source) {
                is DragSource.DrawerApp -> source.orderKey
                is DragSource.DrawerFolder -> source.orderKey
                else -> null
            } ?: return@LaunchedEffect
            // A short dwell keeps icons from shuffling while the finger just passes over them.
            // An app heading into a folder crosses the folder's edge first, so wait longer there.
            val overFolderEdge = hoverKey?.endsWith(":entry") == true
            val draggingApp = dragController.payload?.source is DragSource.DrawerApp
            delay(if (overFolderEdge && draggingApp) 420 else 140)
            val keys = entries.map { it.orderKey }
            val base = dragController.drawerPreview
                ?.takeIf { it.categoryId == dragCategoryId && it.movingKey == movingKey }
                ?: DrawerReorderPreview(dragCategoryId, movingKey, keys, keys)
            dragController.drawerPreview = base.movedOnto(over.orderKey)
        }
        // The saved order arrived (or the category changed): drop the preview.
        LaunchedEffect(entries) {
            val current = dragController.drawerPreview
            if (!dragController.isDragging && current?.categoryId == dragCategoryId) {
                dragController.drawerPreview = null
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides gridDirection) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(settings.drawerColumns.coerceIn(4, 6)),
            reverseLayout = bottomRightFlow,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollEdgeShadows(gridState, reverseLayout = bottomRightFlow),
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
                items(shownEntries, key = { it.orderKey }) { entry ->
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
                                val dragKey = drawerDragKey(entry.orderKey)
                                val hidden = dragController?.isHidden(dragKey) == true
                                Box(
                                    modifier = Modifier
                                        .animateItem(fadeInSpec = null, fadeOutSpec = null)
                                        .clip(RoundedCornerShape(12.dp))
                                        .then(tileHighlight)
                                        .then(
                                            if (dragController != null && !isReordering) {
                                                Modifier.homeDragSource(
                                                    controller = dragController,
                                                    payload = {
                                                        DragPayload(
                                                            source = DragSource.DrawerApp(app.packageName, dragCategoryId, entry.orderKey),
                                                            isFolder = false,
                                                            sourceKey = dragKey,
                                                            packageName = app.packageName
                                                        )
                                                    },
                                                    onTap = { onLaunchApp(app) },
                                                    onLongPress = { onAppActions(app) },
                                                    onLongPressHaptic = onHaptic
                                                )
                                            } else {
                                                Modifier.combinedClickable(
                                                    role = Role.Button,
                                                    onClick = {
                                                        if (isReordering) onTapEntryInReorder(entry.orderKey)
                                                        else onLaunchApp(app)
                                                    },
                                                    onLongClick = {
                                                        if (isReordering) {
                                                            onTapEntryInReorder(entry.orderKey)
                                                        } else {
                                                            onHaptic()
                                                            onAppActions(app)
                                                        }
                                                    },
                                                    onLongClickLabel = "App actions"
                                                )
                                            }
                                        )
                                        .graphicsLayer { alpha = if (hidden) 0f else 1f }
                                        .semantics { contentDescription = app.label },
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                            .clearAndSetSemantics {},
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        val appBadge = if (settings.showNotificationBadges) {
                                            badgeCounts[app.packageName] ?: 0
                                        } else {
                                            0
                                        }
                                        AdaptiveAppIcon(
                                            app = app,
                                            appRepository = appRepository,
                                            appearance = settings.iconAppearance,
                                            size = iconSize,
                                            badgeCount = appBadge,
                                            showBadgeCount = settings.showNotificationCount,
                                            highlightNew = settings.highlightNewApps && app.isNewlyInstalled(nowMs),
                                            modifier = if (dragController != null && dragCategoryId != null) {
                                                Modifier
                                                    .homeDropTarget(
                                                        controller = dragController,
                                                        key = dragKey,
                                                        target = DropTarget.DrawerEntry(dragCategoryId, entry.orderKey),
                                                        layer = DragLayer.DRAWER
                                                    )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        if (settings.showDrawerLabels) {
                                            Spacer(Modifier.height(3.dp))
                                            val baseLabelStyle = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = labelFontSize,
                                                lineHeight = (settings.drawerLabelSizeSp.coerceIn(10, 16) + 3).sp
                                            )
                                            Text(
                                                text = app.label,
                                                style = if (useShadow) {
                                                    baseLabelStyle.copy(
                                                        shadow = Shadow(Color.Black, Offset(0f, 1f), blurRadius = 2f)
                                                    )
                                                } else {
                                                    baseLabelStyle
                                                },
                                                color = primaryText,
                                                textAlign = TextAlign.Center,
                                                minLines = labelLines,
                                                maxLines = labelLines,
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
                                        if (isReordering) {
                                            onTapEntryInReorder(entry.orderKey)
                                        } else {
                                            onHaptic()
                                            onFolderActions(entry.folder)
                                        }
                                    },
                                    dragController = if (isReordering) null else dragController,
                                    dragKey = drawerDragKey(entry.orderKey),
                                    dragCategoryId = dragCategoryId,
                                    orderKey = entry.orderKey,
                                    onDragLongPress = { onFolderActions(entry.folder) },
                                    onHaptic = onHaptic,
                                    modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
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
    onLongClick: () -> Unit,
    dragController: HomeDragController? = null,
    dragKey: String = "",
    dragCategoryId: String? = null,
    orderKey: String = "",
    onDragLongPress: () -> Unit = onLongClick,
    onHaptic: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val hidden = dragController?.isHidden(dragKey) == true
    val hovered = dragController?.hoverKey == dragKey
    val iconSize = settings.drawerIconSizeDp.coerceIn(40, 64).dp
    val labelFontSize = settings.drawerLabelSizeSp.coerceIn(10, 16).sp
    val labelLines = if (settings.drawerTwoLineLabels) 2 else 1
    val folderBg = when {
        folder.customColor != null -> Color(folder.customColor.toInt()).copy(alpha = 0.88f)
        settings.folderBackgroundMode == FolderBackgroundMode.LIGHT -> Color.White.copy(alpha = 0.80f)
        settings.folderBackgroundMode == FolderBackgroundMode.DARK -> Color(0xFF141824).copy(alpha = 0.88f)
        else -> when (settings.surfaceStyle) {
            SurfaceStyle.MATERIAL_EXPRESSIVE -> scheme.surfaceContainerHighest
            SurfaceStyle.FLAT -> Color(0xFF232836)
            SurfaceStyle.GLASS -> Color(0x66222A3E)
        }
    }
    val previewStyle = settings.folderPreviewStyle
    val innerPadding = when (previewStyle) {
        FolderPreviewStyle.CONTAINED -> 5.dp
        FolderPreviewStyle.CLIPPED -> 1.dp
        FolderPreviewStyle.UNCLIPPED -> 0.dp
    }
    val cellSpacing = when (previewStyle) {
        FolderPreviewStyle.CONTAINED -> 3.dp
        FolderPreviewStyle.CLIPPED -> 2.dp
        FolderPreviewStyle.UNCLIPPED -> 3.dp
    }
    val miniIconSize = when (previewStyle) {
        FolderPreviewStyle.CONTAINED -> ((settings.drawerIconSizeDp.coerceIn(40, 64) - 14) / 2).coerceIn(14, 24).dp
        FolderPreviewStyle.CLIPPED -> ((settings.drawerIconSizeDp.coerceIn(40, 64) - 4) / 2).coerceIn(18, 29).dp
        FolderPreviewStyle.UNCLIPPED -> ((settings.drawerIconSizeDp.coerceIn(40, 64) - 4) / 2).coerceIn(18, 29).dp
    }
    val tileContainerModifier = when (previewStyle) {
        FolderPreviewStyle.UNCLIPPED -> Modifier.size(iconSize)
        FolderPreviewStyle.CONTAINED, FolderPreviewStyle.CLIPPED -> Modifier
            .size(iconSize)
            .clip(RoundedCornerShape(16.dp))
            .background(folderBg)
            .border(
                width = 1.dp,
                color = when (settings.folderBackgroundMode) {
                    FolderBackgroundMode.LIGHT -> Color.Black.copy(alpha = 0.10f)
                    FolderBackgroundMode.DARK -> Color.White.copy(alpha = 0.16f)
                    FolderBackgroundMode.AUTO -> if (settings.surfaceStyle == SurfaceStyle.GLASS) {
                        Color.White.copy(alpha = 0.22f)
                    } else {
                        scheme.outlineVariant.copy(alpha = 0.35f)
                    }
                },
                shape = RoundedCornerShape(16.dp)
            )
            .padding(innerPadding)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(highlightModifier)
            .then(
                if (dragController != null) {
                    Modifier.homeDragSource(
                        controller = dragController,
                        payload = {
                            DragPayload(
                                source = DragSource.DrawerFolder(folder.id, dragCategoryId, orderKey),
                                isFolder = true,
                                sourceKey = dragKey,
                                folderId = folder.id
                            )
                        },
                        onTap = onClick,
                        onLongPress = onDragLongPress,
                        onLongPressHaptic = onHaptic
                    )
                } else {
                    Modifier.combinedClickable(
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = "Folder actions"
                    )
                }
            )
            .graphicsLayer { alpha = if (hidden) 0f else 1f }
            .semantics { contentDescription = "${folder.name} folder" },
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
                    .then(
                        if (dragController != null) {
                            // The middle of the icon takes an app inside; its edges reorder around it.
                            Modifier
                                .homeDropTarget(
                                    dragController,
                                    dragKey,
                                    DropTarget.DrawerFolder(folder.id),
                                    layer = DragLayer.DRAWER,
                                    hitInset = 0.14f
                                )
                                .then(
                                    if (dragCategoryId != null) {
                                        Modifier.homeDropTarget(
                                            dragController,
                                            "$dragKey:entry",
                                            DropTarget.DrawerEntry(dragCategoryId, orderKey),
                                            layer = DragLayer.DRAWER
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .dropHoverHighlight(hovered = hovered, absorbs = true)
                        } else {
                            Modifier
                        }
                    )
                    .then(tileContainerModifier),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(cellSpacing),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (row in 0 until 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(cellSpacing)) {
                            for (col in 0 until 2) {
                                val app = apps.getOrNull(row * 2 + col)
                                if (app != null) {
                                    AdaptiveAppIcon(
                                        app = app,
                                        appRepository = appRepository,
                                        appearance = settings.iconAppearance,
                                        size = miniIconSize
                                    )
                                } else {
                                    Box(Modifier.size(miniIconSize))
                                }
                            }
                        }
                    }
                }
            }
            if (settings.showDrawerLabels) {
                Spacer(Modifier.height(3.dp))
                val baseLabelStyle = MaterialTheme.typography.labelSmall.copy(
                    fontSize = labelFontSize,
                    lineHeight = (settings.drawerLabelSizeSp.coerceIn(10, 16) + 3).sp
                )
                Text(
                    text = folder.name,
                    style = if (useShadow) {
                        baseLabelStyle.copy(
                            shadow = Shadow(Color.Black, Offset(0f, 1f), blurRadius = 2f)
                        )
                    } else {
                        baseLabelStyle
                    },
                    color = primaryText,
                    textAlign = TextAlign.Center,
                    minLines = labelLines,
                    maxLines = labelLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryTabs(
    categories: List<DrawerCategory>,
    pagerState: PagerState,
    surfaceStyle: SurfaceStyle,
    showLabels: Boolean,
    onSelectCategory: (DrawerCategory) -> Unit,
    onLongPressCategory: (DrawerCategory) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val pillShape = RoundedCornerShape(20.dp)
    val density = LocalDensity.current
    val tabHeight = if (showLabels) 48.dp else 40.dp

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
        val tabCount = categories.size.coerceAtLeast(1)
        val tabWidth = maxWidth / tabCount
        val tabWidthPx = with(density) { tabWidth.toPx() }
        // Recomposes tabs only when the rounded selected index changes, not every swipe frame.
        val visualSelectedIndex by remember(pagerState, tabCount) {
            derivedStateOf {
                (((pagerState.currentPage + pagerState.currentPageOffsetFraction.roundToInt()) % tabCount) + tabCount) % tabCount
            }
        }

        // Single live-tracked sliding pill indicator (zero lag during swipes). The pager offset
        // is read inside the layer block so swipes only invalidate the layer, not composition.
        Box(
            modifier = Modifier
                .width(tabWidth)
                .height(tabHeight)
                .graphicsLayer {
                    val modCurrent = ((pagerState.currentPage % tabCount) + tabCount) % tabCount
                    val rawActive = modCurrent + pagerState.currentPageOffsetFraction
                    val activePage = rawActive.coerceIn(0f, (tabCount - 1).toFloat())
                    translationX = activePage * tabWidthPx
                }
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
                        .heightIn(min = tabHeight)
                        .clip(pillShape)
                        .combinedClickable(
                            role = Role.Tab,
                            onClick = { onSelectCategory(category) },
                            onLongClick = { onLongPressCategory(category) },
                            onLongClickLabel = "Manage category"
                        )
                        .semantics { contentDescription = category.label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = LauncherIconGlyphs.resolve(category.iconKey),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = color
                    )
                    if (showLabels) {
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategorySideRail(
    categories: List<DrawerCategory>,
    pagerState: PagerState,
    surfaceStyle: SurfaceStyle,
    showLabels: Boolean,
    onSelectCategory: (DrawerCategory) -> Unit,
    onLongPressCategory: (DrawerCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val pillShape = RoundedCornerShape(18.dp)
    val tabCount = categories.size.coerceAtLeast(1)
    val visualSelectedIndex by remember(pagerState, tabCount) {
        derivedStateOf {
            (((pagerState.currentPage + pagerState.currentPageOffsetFraction.roundToInt()) % tabCount) + tabCount) % tabCount
        }
    }
    val railWidth = if (showLabels) 62.dp else 48.dp
    val railScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .width(railWidth)
            .launcherSurface(
                style = surfaceStyle,
                shape = RoundedCornerShape(22.dp),
                glassAlpha = 0.78f,
                tint = GlassColors.SurfaceElevated
            )
            .verticalScrollEdgeShadows(
                railScrollState,
                shadowHeight = 14.dp,
                showScrollIndicator = false
            )
            .verticalScroll(railScrollState)
            .padding(4.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        categories.forEachIndexed { index, category ->
            val selected = visualSelectedIndex == index
            val color = when {
                surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE && selected -> scheme.onPrimaryContainer
                surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE -> scheme.onSurfaceVariant
                selected -> GlassColors.AccentSoft
                else -> GlassColors.TextSecondary
            }
            val selectedBg = when {
                !selected -> Modifier
                surfaceStyle == SurfaceStyle.MATERIAL_EXPRESSIVE -> Modifier.background(scheme.primaryContainer, pillShape)
                surfaceStyle == SurfaceStyle.FLAT -> Modifier.background(Color.White.copy(alpha = 0.14f), pillShape)
                else -> Modifier
                    .background(GlassColors.AccentBlue.copy(alpha = 0.22f), pillShape)
                    .border(1.dp, GlassColors.AccentBlue.copy(alpha = 0.45f), pillShape)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (showLabels) 48.dp else 40.dp)
                    .clip(pillShape)
                    .then(selectedBg)
                    .combinedClickable(
                        role = Role.Tab,
                        onClick = { onSelectCategory(category) },
                        onLongClick = { onLongPressCategory(category) },
                        onLongClickLabel = "Manage category"
                    )
                    .padding(horizontal = 2.dp, vertical = 4.dp)
                    .semantics { contentDescription = category.label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = LauncherIconGlyphs.resolve(category.iconKey),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = color
                )
                if (showLabels) {
                    Text(
                        text = category.shortLabel,
                        color = color,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {}
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryContextSheet(
    category: DrawerCategory,
    canHide: Boolean,
    onDismiss: () -> Unit,
    onAddCategory: () -> Unit,
    onRename: () -> Unit,
    onEditIcon: () -> Unit,
    onHide: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surfaceContainerLow,
        contentColor = scheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = category.label,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            ListItem(
                headlineContent = { Text("Add category") },
                leadingContent = { Icon(Icons.Outlined.Add, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(role = Role.Button, onClick = onAddCategory)
            )
            ListItem(
                headlineContent = { Text("Rename category") },
                leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(role = Role.Button, onClick = onRename)
            )
            ListItem(
                headlineContent = { Text("Edit icon") },
                leadingContent = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(role = Role.Button, onClick = onEditIcon)
            )
            if (canHide) {
                ListItem(
                    headlineContent = { Text("Hide category") },
                    leadingContent = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button, onClick = onHide)
                )
            }
            if (onDelete != null) {
                ListItem(
                    headlineContent = { Text("Remove category", color = scheme.error) },
                    leadingContent = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = scheme.error) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button, onClick = onDelete)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onConfirm: (label: String, iconKey: String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("star") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add category") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icon", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LauncherIconGlyphs.all.forEach { glyph ->
                        val selected = selectedIconKey == glyph.key
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerHighest)
                                .clickable(role = Role.Button) { selectedIconKey = glyph.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = glyph.icon,
                                contentDescription = glyph.label,
                                tint = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), selectedIconKey) },
                enabled = name.trim().isNotEmpty()
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryIconPickerDialog(
    categoryLabel: String,
    currentIconKey: String,
    onDismiss: () -> Unit,
    onSelectIcon: (String) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Icon for $categoryLabel") },
        text = {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LauncherIconGlyphs.all.forEach { glyph ->
                    val selected = currentIconKey == glyph.key
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerHighest)
                            .clickable(role = Role.Button) { onSelectIcon(glyph.key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = glyph.icon,
                            contentDescription = glyph.label,
                            tint = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

fun drawerDragKey(orderKey: String) = "drawer:$orderKey"

/** Strip at the top of the drawer: hover a dragged app over it to continue on the home screen. */
@Composable
private fun DrawerHandOffStrip(controller: HomeDragController, modifier: Modifier = Modifier) {
    val visible = controller.isDragging &&
        controller.activeLayer == DragLayer.DRAWER &&
        controller.payload?.source is DragSource.DrawerApp
    val appear by animateFloatAsState(if (visible) 1f else 0f, tween(160), label = "handOffStrip")
    if (appear <= 0.01f) return
    val scheme = MaterialTheme.colorScheme
    val hot = controller.hoverHandOff
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(64.dp)
            .graphicsLayer {
                alpha = appear
                translationY = (1f - appear) * -24.dp.toPx()
            }
            .drawerHandOffZone(controller)
            .clip(RoundedCornerShape(20.dp))
            .background(if (hot) scheme.primaryContainer else scheme.surfaceContainerHighest.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = null,
                tint = if (hot) scheme.onPrimaryContainer else scheme.onSurface
            )
            Text(
                text = "Drop on Home",
                style = MaterialTheme.typography.titleSmall,
                color = if (hot) scheme.onPrimaryContainer else scheme.onSurface
            )
        }
    }
}
