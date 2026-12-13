package dev.uzukip.launcher.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.CustomIconImageStore
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.data.BackupExportFormat
import dev.uzukip.launcher.data.LauncherBackupManager
import dev.uzukip.launcher.data.LauncherPreferencesRepository
import dev.uzukip.launcher.data.PersistedLauncherState
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.CustomIconOverride
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DrawerCategory
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.DragSource
import dev.uzukip.launcher.model.DrawerGridEntry
import dev.uzukip.launcher.model.DropTarget
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.HomeFolderItem
import dev.uzukip.launcher.model.HomeLayout
import dev.uzukip.launcher.model.HomeLayoutOps
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.IconAppearanceConfig
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SettingsRoute
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LauncherUiState(
    val isLoading: Boolean = true,
    val allApps: List<AppInfo> = emptyList(),
    val drawerEntriesByCategoryId: Map<String, List<DrawerGridEntry>> = emptyMap(),
    val allDrawerEntries: List<DrawerGridEntry> = emptyList(),
    val drawerFolders: List<DrawerFolder> = emptyList(),
    val customOrderedCategoryIds: Set<String> = emptySet(),
    val hiddenApps: List<AppInfo> = emptyList(),
    val dockPages: List<DockPage> = listOf(DockPage(), DockPage()),
    val homeWidgets: List<HomeWidgetItem> = emptyList(),
    val homeShortcuts: List<HomeShortcutItem> = emptyList(),
    val homeFolders: List<HomeFolderItem> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val activeOverlay: LauncherOverlay = LauncherOverlay.NONE,
    val initialSettingsRoute: SettingsRoute = SettingsRoute.HOME,
    val selectedCategory: AppCategory = AppCategory.COMMUNICATION,
    val selectedCategoryId: String = AppCategory.COMMUNICATION.id,
    val searchQuery: String = "",
    val focusSearchOnOpen: Boolean = false,
    val isVaultConfigured: Boolean = false,
    val isVaultUnlocked: Boolean = false,
    val vaultKeyVerifiedStep: Boolean = false,
    val vaultBiometricVerifiedStep: Boolean = false,
    val statusMessage: String? = null
) {
    /**
     * Quick Search matches for [searchQuery]. Computed on access, so UI callers should
     * memoize it (see `AppDrawerSheet`) keyed on the query and app inputs.
     */
    val searchResults: List<AppInfo>
        get() = computeSearchResults(
            query = searchQuery,
            allApps = allApps,
            hiddenApps = hiddenApps,
            categories = settings.allDrawerCategories
        )

    fun resolveApp(packageName: String?): AppInfo? {
        if (packageName.isNullOrBlank()) return null
        return allApps.firstOrNull { it.packageName == packageName }
    }
}

fun computeSearchResults(
    query: String,
    allApps: List<AppInfo>,
    hiddenApps: List<AppInfo>,
    categories: List<DrawerCategory>
): List<AppInfo> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    val hiddenSet = hiddenApps.mapTo(HashSet(hiddenApps.size)) { it.packageName }
    val catLabelById = categories.associate { it.id to it.label }
    return allApps
        .asSequence()
        .filter { it.packageName !in hiddenSet }
        .map { it to it.label.lowercase() }
        .filter { (app, label) ->
            label.contains(q) ||
                app.defaultLabel.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q) ||
                (catLabelById[app.categoryId] ?: app.category.label).lowercase().contains(q)
        }
        .sortedWith(
            compareByDescending<Pair<AppInfo, String>> { it.second.startsWith(q) }
                .thenBy { it.second }
        )
        .map { it.first }
        .toList()
}

/** Inputs that affect app/category/folder derivation. Transient UI state is excluded on purpose. */
private data class DerivedAppsInputs(
    val apps: List<AppInfo>,
    val categories: List<DrawerCategory>,
    val categoryOverrides: Map<String, String>,
    val appLabelOverrides: Map<String, String>,
    val appIconOverrides: Map<String, CustomIconOverride>,
    val hiddenPackages: Set<String>,
    val drawerFolders: List<DrawerFolder>,
    val customCategoryOrder: Map<String, List<String>>
)

private data class DerivedApps(
    val allApps: List<AppInfo>,
    val hiddenApps: List<AppInfo>,
    val drawerEntriesByCategoryId: Map<String, List<DrawerGridEntry>>,
    val allDrawerEntries: List<DrawerGridEntry>,
    val customOrderedCategoryIds: Set<String>
)

private data class DerivedSnapshot(
    val persisted: PersistedLauncherState,
    val apps: DerivedApps
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val appRepository = AppRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)

    private val rawApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val activeOverlay = MutableStateFlow(LauncherOverlay.NONE)
    private val initialSettingsRoute = MutableStateFlow(SettingsRoute.HOME)
    private val selectedCategoryId = MutableStateFlow(AppCategory.COMMUNICATION.id)
    private val searchQuery = MutableStateFlow("")
    private val focusSearchOnOpen = MutableStateFlow(false)
    private val isVaultUnlocked = MutableStateFlow(false)
    private val vaultKeyVerifiedStep = MutableStateFlow(false)
    private val vaultBiometricVerifiedStep = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    private data class EphemeralState(
        val activeOverlay: LauncherOverlay,
        val initialSettingsRoute: SettingsRoute,
        val selectedCategoryId: String,
        val searchQuery: String,
        val focusSearchOnOpen: Boolean,
        val isVaultUnlocked: Boolean,
        val vaultKeyVerifiedStep: Boolean,
        val vaultBiometricVerifiedStep: Boolean,
        val statusMessage: String?
    )

    private val ephemeralFlow = combine(
        combine(activeOverlay, initialSettingsRoute, selectedCategoryId, searchQuery, focusSearchOnOpen) { a, b, c, d, e ->
            listOf<Any?>(a, b, c, d, e)
        },
        combine(isVaultUnlocked, vaultKeyVerifiedStep, vaultBiometricVerifiedStep, statusMessage) { a, b, c, d ->
            listOf<Any?>(a, b, c, d)
        }
    ) { first, second ->
        EphemeralState(
            activeOverlay = first[0] as LauncherOverlay,
            initialSettingsRoute = first[1] as SettingsRoute,
            selectedCategoryId = first[2] as String,
            searchQuery = first[3] as String,
            focusSearchOnOpen = first[4] as Boolean,
            isVaultUnlocked = second[0] as Boolean,
            vaultKeyVerifiedStep = second[1] as Boolean,
            vaultBiometricVerifiedStep = second[2] as Boolean,
            statusMessage = second[3] as String?
        )
    }

    // Only touched from the derivation flow below, which runs sequentially.
    private var lastDerivedInputs: DerivedAppsInputs? = null
    private var lastDerivedApps: DerivedApps? = null

    // Heavy app/category/folder derivation runs off the main thread and only when its inputs
    // change, so search typing, overlays, and status messages never re-sort the app list.
    private val derivedFlow = combine(rawApps, prefsRepo.stateFlow) { apps, persisted ->
        DerivedSnapshot(persisted, deriveApps(apps, persisted))
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<LauncherUiState> = combine(
        isLoading,
        derivedFlow,
        ephemeralFlow
    ) { loading, derived, ephemeral ->
        buildUiState(loading, derived, ephemeral)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    init {
        viewModelScope.launch {
            val persisted = prefsRepo.stateFlow.first()
            val savedId = persisted.settings.lastCategoryId
            if (persisted.settings.allDrawerCategories.any { it.id == savedId }) {
                selectedCategoryId.value = savedId
            }
            refreshApps()
        }
    }

    private fun deriveApps(apps: List<AppInfo>, persisted: PersistedLauncherState): DerivedApps {
        val inputs = DerivedAppsInputs(
            apps = apps,
            categories = persisted.settings.allDrawerCategories,
            categoryOverrides = persisted.categoryOverrides,
            appLabelOverrides = persisted.appLabelOverrides,
            appIconOverrides = persisted.appIconOverrides,
            hiddenPackages = persisted.hiddenPackages,
            drawerFolders = persisted.drawerFolders,
            customCategoryOrder = persisted.customCategoryOrder
        )
        val cached = lastDerivedApps
        if (cached != null && inputs == lastDerivedInputs) return cached
        val derived = computeDerivedApps(apps, persisted)
        lastDerivedInputs = inputs
        lastDerivedApps = derived
        return derived
    }

    private fun computeDerivedApps(apps: List<AppInfo>, persisted: PersistedLauncherState): DerivedApps {
        val validCategoryIds = persisted.settings.allDrawerCategories.map { it.id }.toSet()
        val recategorized = apps.map { app ->
            val overrideId = persisted.categoryOverrides[app.packageName]?.takeIf { it in validCategoryIds }
            val effectiveCategoryId = overrideId ?: app.category.id
            val effectiveEnum = AppCategory.fromId(effectiveCategoryId) ?: app.category
            val customLabel = persisted.appLabelOverrides[app.packageName]?.trim()?.takeIf { it.isNotEmpty() }
            val customIcon = persisted.appIconOverrides[app.packageName]
            app.copy(
                label = customLabel ?: app.defaultLabel,
                category = effectiveEnum,
                categoryId = effectiveCategoryId,
                customIcon = customIcon
            )
        }
        val hiddenSet = persisted.hiddenPackages
        val visible = recategorized.filter { it.packageName !in hiddenSet }
        val hidden = recategorized.filter { it.packageName in hiddenSet }

        val visibleByPkg = visible.associateBy { it.packageName }
        val customOrderedCategoryIds = persisted.customCategoryOrder.keys

        // Group and sort once instead of filtering + sorting the full list per category.
        val visibleSortedByLabel = visible.sortedBy { it.label.lowercase() }
        val sortedAppsByCategoryId = visibleSortedByLabel.groupBy { it.categoryId }
        val foldersByCategoryId = persisted.drawerFolders.groupBy { it.categoryId }
        val entriesByCategoryId = persisted.settings.allDrawerCategories.associate { drawerCat ->
            val catId = drawerCat.id
            val catApps = sortedAppsByCategoryId[catId].orEmpty()
            val catFolders = foldersByCategoryId[catId].orEmpty()
                .map { folder ->
                    val folderApps = folder.packageNames.mapNotNull { visibleByPkg[it] }
                    DrawerGridEntry.FolderEntry(folder = folder, apps = folderApps)
                }
            val folderedPackages = catFolders
                .flatMap { entry -> entry.apps.map { it.packageName } }
                .toSet()
            val looseApps = catApps
                .filterNot { it.packageName in folderedPackages }
                .map { DrawerGridEntry.AppEntry(it) }

            val defaultEntries: List<DrawerGridEntry> =
                catFolders.sortedBy { it.folder.name.lowercase() } + looseApps

            val customOrder = persisted.customCategoryOrder[catId]
            val ordered = if (customOrder == null) {
                defaultEntries
            } else {
                val rankMap = customOrder.withIndex().associate { (i, key) -> key to i }
                defaultEntries.sortedWith(
                    compareBy<DrawerGridEntry> { rankMap[it.orderKey] ?: Int.MAX_VALUE }
                        .thenBy { entry ->
                            when (entry) {
                                is DrawerGridEntry.FolderEntry -> entry.folder.name.lowercase()
                                is DrawerGridEntry.AppEntry -> entry.app.label.lowercase()
                            }
                        }
                )
            }
            catId to ordered
        }

        val allFolders = persisted.drawerFolders.map { folder ->
            val folderApps = folder.packageNames.mapNotNull { visibleByPkg[it] }
            DrawerGridEntry.FolderEntry(folder = folder, apps = folderApps)
        }
        val allFolderedPackages = allFolders
            .flatMap { entry -> entry.apps.map { it.packageName } }
            .toSet()
        val allLooseApps = visibleSortedByLabel
            .filterNot { it.packageName in allFolderedPackages }
            .map { DrawerGridEntry.AppEntry(it) }
        val allDrawerEntries: List<DrawerGridEntry> =
            allFolders.sortedBy { it.folder.name.lowercase() } + allLooseApps

        return DerivedApps(
            allApps = recategorized,
            hiddenApps = hidden,
            drawerEntriesByCategoryId = entriesByCategoryId,
            allDrawerEntries = allDrawerEntries,
            customOrderedCategoryIds = customOrderedCategoryIds
        )
    }

    private fun buildUiState(
        loading: Boolean,
        derived: DerivedSnapshot,
        ephemeral: EphemeralState
    ): LauncherUiState {
        val persisted = derived.persisted
        val apps = derived.apps
        val hiddenSet = persisted.hiddenPackages
        val visibleDrawerCategories = persisted.settings.visibleDrawerCategories
        val effectiveSelectedCategoryId = if (visibleDrawerCategories.any { it.id == ephemeral.selectedCategoryId }) {
            ephemeral.selectedCategoryId
        } else {
            visibleDrawerCategories.first().id
        }
        val effectiveSelectedEnum = AppCategory.fromId(effectiveSelectedCategoryId) ?: AppCategory.COMMUNICATION

        return LauncherUiState(
            isLoading = loading,
            allApps = apps.allApps,
            drawerEntriesByCategoryId = apps.drawerEntriesByCategoryId,
            allDrawerEntries = apps.allDrawerEntries,
            drawerFolders = persisted.drawerFolders,
            customOrderedCategoryIds = apps.customOrderedCategoryIds,
            hiddenApps = apps.hiddenApps,
            dockPages = persisted.dockPages,
            homeWidgets = persisted.homeWidgets,
            homeShortcuts = persisted.homeShortcuts.filterNot { it.packageName in hiddenSet },
            homeFolders = persisted.homeFolders,
            settings = persisted.settings,
            activeOverlay = ephemeral.activeOverlay,
            initialSettingsRoute = ephemeral.initialSettingsRoute,
            selectedCategory = effectiveSelectedEnum,
            selectedCategoryId = effectiveSelectedCategoryId,
            searchQuery = ephemeral.searchQuery,
            focusSearchOnOpen = ephemeral.focusSearchOnOpen,
            isVaultConfigured = persisted.isVaultConfigured,
            isVaultUnlocked = ephemeral.isVaultUnlocked,
            vaultKeyVerifiedStep = ephemeral.vaultKeyVerifiedStep,
            vaultBiometricVerifiedStep = ephemeral.vaultBiometricVerifiedStep,
            statusMessage = ephemeral.statusMessage
        )
    }

    fun refreshApps() {
        viewModelScope.launch {
            isLoading.value = true
            val persisted = prefsRepo.current()
            val apps = appRepository.loadInstalledApps(persisted.categoryOverrides)
            rawApps.value = apps
            if (!persisted.dockSeeded && apps.isNotEmpty()) {
                seedInitialDock(apps)
            }
            isLoading.value = false
        }
    }

    private suspend fun seedInitialDock(apps: List<AppInfo>) {
        // Pick up to 5 sensible primary apps for Page 1 and up to 5 secondary apps for Page 2.
        val preferredPage1 = listOf(
            listOf("camera"),
            listOf("youtube", "gallery", "photos", "music"),
            listOf("browser", "chrome", "brave", "firefox", "webview"),
            listOf("messaging", "sms", "whatsapp", "telegram", "contacts", "dialer", "phone"),
            listOf("settings")
        )
        val chosen = mutableListOf<String>()
        for (group in preferredPage1) {
            val match = apps.firstOrNull { app ->
                app.packageName !in chosen &&
                    group.any { kw ->
                        app.packageName.lowercase().contains(kw) ||
                            app.label.lowercase().contains(kw)
                    }
            }
            if (match != null) chosen.add(match.packageName)
        }
        // Fill remaining slots on Page 1 with first available apps.
        for (app in apps) {
            if (chosen.size >= DockPage.DOCK_COLUMNS) break
            if (app.packageName !in chosen) chosen.add(app.packageName)
        }
        val page1Slots = List(DockPage.DOCK_COLUMNS) { idx -> chosen.getOrNull(idx) }

        val page2Chosen = apps
            .filter { it.packageName !in chosen }
            .take(DockPage.DOCK_COLUMNS)
            .map { it.packageName }
        val page2Slots = List(DockPage.DOCK_COLUMNS) { idx -> page2Chosen.getOrNull(idx) }

        prefsRepo.saveDockPages(
            pages = listOf(DockPage(page1Slots), DockPage(page2Slots)),
            markSeeded = true
        )
    }

    fun prepareDrawerForDrag() {
        val current = uiState.value
        if (!current.settings.rememberLastCategory) {
            selectedCategoryId.value = current.settings.visibleDrawerCategories.first().id
        }
        focusSearchOnOpen.value = false
        searchQuery.value = ""
    }

    fun openDrawer(focusSearch: Boolean = false) {
        val current = uiState.value
        if (!current.settings.rememberLastCategory) {
            selectedCategoryId.value = current.settings.visibleDrawerCategories.first().id
        }
        focusSearchOnOpen.value = focusSearch
        if (!focusSearch) searchQuery.value = ""
        activeOverlay.value = LauncherOverlay.DRAWER
    }

    fun closeOverlay() {
        activeOverlay.value = LauncherOverlay.NONE
        initialSettingsRoute.value = SettingsRoute.HOME
        searchQuery.value = ""
        focusSearchOnOpen.value = false
        lockVault()
    }

    fun openSettings(route: SettingsRoute = SettingsRoute.HOME) {
        initialSettingsRoute.value = route
        activeOverlay.value = LauncherOverlay.SETTINGS
    }

    fun openHiddenVault() {
        lockVault()
        activeOverlay.value = LauncherOverlay.HIDDEN_VAULT
    }

    fun selectCategory(category: AppCategory) {
        selectCategoryId(category.id)
    }

    fun selectCategoryId(categoryId: String) {
        selectedCategoryId.value = categoryId
        val settings = uiState.value.settings
        if (!settings.rememberLastCategory) return
        // Skip the DataStore transaction when the persisted ID already matches. The fast path
        // is only trusted while no write is in flight, since uiState may not reflect it yet.
        if (pendingCategoryWrites == 0 && settings.lastCategoryId == categoryId) return
        pendingCategoryWrites++
        viewModelScope.launch {
            try {
                prefsRepo.updateSettings { current ->
                    if (current.lastCategoryId == categoryId) current else current.copy(lastCategoryId = categoryId)
                }
            } finally {
                pendingCategoryWrites--
            }
        }
    }

    // Main-thread only: number of lastCategoryId writes launched but not yet committed.
    private var pendingCategoryWrites = 0

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun clearSearchFocusRequest() {
        focusSearchOnOpen.value = false
    }

    fun launchApp(app: AppInfo) {
        val launched = appRepository.launchApp(app)
        if (!launched) {
            showStatus("Unable to launch ${app.label}")
        } else if (uiState.value.settings.closeDrawerOnLaunch && activeOverlay.value == LauncherOverlay.DRAWER) {
            closeOverlay()
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        val launched = appRepository.launchShortcut(shortcut.shortcutInfo)
        if (!launched) {
            showStatus("Unable to open ${shortcut.label}")
        } else if (uiState.value.settings.closeDrawerOnLaunch && activeOverlay.value == LauncherOverlay.DRAWER) {
            closeOverlay()
        }
    }

    fun addHomeWidget(widget: HomeWidgetItem) {
        viewModelScope.launch {
            val updated = uiState.value.homeWidgets.filterNot { it.appWidgetId == widget.appWidgetId } + widget.clamped()
            prefsRepo.saveHomeWidgets(updated)
        }
    }

    fun updateHomeWidget(widget: HomeWidgetItem) {
        viewModelScope.launch {
            val clamped = widget.clamped()
            val updated = uiState.value.homeWidgets.map { existing ->
                if (existing.appWidgetId == clamped.appWidgetId) clamped else existing
            }
            prefsRepo.saveHomeWidgets(updated)
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        viewModelScope.launch {
            val updated = uiState.value.homeWidgets.filterNot { it.appWidgetId == appWidgetId }
            prefsRepo.saveHomeWidgets(updated)
            showStatus("Widget removed")
        }
    }

    fun addAppToHome(app: AppInfo) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val existing = persisted.homeShortcuts
            val (col, row) = nextHomeTilePosition(occupiedHomeTiles(persisted.homeShortcuts, persisted.homeFolders))
            val item = HomeShortcutItem(
                id = UUID.randomUUID().toString(),
                packageName = app.packageName,
                label = app.label,
                shortcutId = null,
                col = col,
                row = row
            ).clamped()
            prefsRepo.saveHomeShortcuts(existing + item)
            showStatus("Added ${app.label} to Home")
        }
    }

    fun addShortcutToHome(shortcut: AppShortcutItem) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val existing = persisted.homeShortcuts
            val (col, row) = nextHomeTilePosition(occupiedHomeTiles(persisted.homeShortcuts, persisted.homeFolders))
            val item = HomeShortcutItem(
                id = UUID.randomUUID().toString(),
                packageName = shortcut.packageName,
                label = shortcut.label,
                shortcutId = shortcut.id,
                col = col,
                row = row
            ).clamped()
            prefsRepo.saveHomeShortcuts(existing + item)
            showStatus("Added \"${shortcut.label}\" to Home")
        }
    }

    fun updateHomeShortcut(item: HomeShortcutItem) {
        viewModelScope.launch {
            val clamped = item.clamped()
            val existing = prefsRepo.current().homeShortcuts
            val updated = existing.map { if (it.id == clamped.id) clamped else it }
            prefsRepo.saveHomeShortcuts(updated)
        }
    }

    fun removeHomeShortcut(shortcutItemId: String) {
        viewModelScope.launch {
            val existing = prefsRepo.current().homeShortcuts
            prefsRepo.saveHomeShortcuts(existing.filterNot { it.id == shortcutItemId })
            showStatus("Removed from Home")
        }
    }

    fun launchHomeShortcut(item: HomeShortcutItem) {
        val launched = if (item.shortcutId != null) {
            appRepository.launchShortcutById(item.packageName, item.shortcutId)
        } else {
            val app = uiState.value.resolveApp(item.packageName)
            if (app != null) appRepository.launchApp(app) else false
        }
        if (!launched) {
            showStatus("Unable to open ${item.label}")
        }
    }

    private fun occupiedHomeTiles(
        shortcuts: List<HomeShortcutItem>,
        folders: List<HomeFolderItem>
    ): List<Pair<Int, Int>> =
        shortcuts.map { it.col to it.row } + folders.filterNot { it.inDock }.map { it.col to it.row }

    fun createFolder(
        name: String,
        category: AppCategory,
        initialPackages: List<String> = emptyList()
    ) {
        createFolderInCategory(name, category.id, initialPackages)
    }

    fun createFolderInCategory(
        name: String,
        categoryId: String,
        initialPackages: List<String> = emptyList()
    ) {
        val trimmed = name.trim().ifBlank { "Folder" }
        viewModelScope.launch {
            val existing = prefsRepo.current().drawerFolders
            val cleaned = existing.map { folder ->
                folder.copy(packageNames = folder.packageNames.filterNot { it in initialPackages })
            }
            val newFolder = DrawerFolder(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                categoryId = categoryId,
                packageNames = initialPackages.distinct()
            )
            prefsRepo.saveDrawerFolders(cleaned + newFolder)
            showStatus("Created folder \"$trimmed\"")
        }
    }

    fun setDrawerFolderColor(folderId: String, colorArgb: Long?) {
        viewModelScope.launch {
            val existing = prefsRepo.current().drawerFolders
            val updated = existing.map { if (it.id == folderId) it.copy(customColor = colorArgb) else it }
            prefsRepo.saveDrawerFolders(updated)
        }
    }

    fun createHomeFolder(
        name: String,
        initialPackages: List<String> = emptyList(),
        customColor: Long? = null
    ) {
        val trimmed = name.trim().ifBlank { "Folder" }
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val (col, row) = nextHomeTilePosition(occupiedHomeTiles(persisted.homeShortcuts, persisted.homeFolders))
            val folder = HomeFolderItem(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                packageNames = initialPackages.distinct(),
                col = col,
                row = row,
                customColor = customColor
            ).clamped()
            prefsRepo.saveHomeFolders(persisted.homeFolders + folder)
            showStatus("Added folder \"$trimmed\" to Home")
        }
    }

    fun updateHomeFolder(folder: HomeFolderItem) {
        viewModelScope.launch {
            val clamped = folder.clamped()
            val existing = prefsRepo.current().homeFolders
            prefsRepo.saveHomeFolders(existing.map { if (it.id == clamped.id) clamped else it })
        }
    }

    fun renameHomeFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = prefsRepo.current().homeFolders
            prefsRepo.saveHomeFolders(existing.map { if (it.id == folderId) it.copy(name = trimmed) else it })
            showStatus("Renamed folder to \"$trimmed\"")
        }
    }

    fun setHomeFolderColor(folderId: String, colorArgb: Long?) {
        viewModelScope.launch {
            val existing = prefsRepo.current().homeFolders
            prefsRepo.saveHomeFolders(existing.map { if (it.id == folderId) it.copy(customColor = colorArgb) else it })
        }
    }

    fun deleteHomeFolder(folderId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val target = persisted.homeFolders.firstOrNull { it.id == folderId }
            prefsRepo.saveHomeFolders(persisted.homeFolders.filterNot { it.id == folderId })
            val slotValue = DockPage.folderSlot(folderId)
            if (persisted.dockPages.any { slotValue in it.slots }) {
                prefsRepo.saveDockPages(
                    persisted.dockPages.map { page -> DockPage(page.slots.map { if (it == slotValue) null else it }) }
                )
            }
            showStatus(if (target?.inDock == true) "Removed folder from Dock" else "Removed folder from Home")
        }
    }

    /** Moves a placed home app into an existing folder, removing it from the home canvas. */
    fun moveHomeShortcutIntoFolder(shortcutItemId: String, folderId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val shortcut = persisted.homeShortcuts.firstOrNull { it.id == shortcutItemId } ?: return@launch
            val target = persisted.homeFolders.firstOrNull { it.id == folderId } ?: return@launch
            prefsRepo.saveHomeFolders(
                persisted.homeFolders.map { folder ->
                    if (folder.id == folderId && shortcut.packageName !in folder.packageNames) {
                        folder.copy(packageNames = folder.packageNames + shortcut.packageName)
                    } else {
                        folder
                    }
                }
            )
            prefsRepo.saveHomeShortcuts(persisted.homeShortcuts.filterNot { it.id == shortcutItemId })
            showStatus("Moved to \"${target.name}\"")
        }
    }

    /** Replaces a placed home app with a new folder at the same spot that contains it. */
    fun createHomeFolderFromShortcut(shortcutItemId: String, name: String) {
        val trimmed = name.trim().ifBlank { "Folder" }
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val shortcut = persisted.homeShortcuts.firstOrNull { it.id == shortcutItemId } ?: return@launch
            val folder = HomeFolderItem(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                packageNames = listOf(shortcut.packageName),
                col = shortcut.col,
                row = shortcut.row
            ).clamped()
            prefsRepo.saveHomeFolders(persisted.homeFolders + folder)
            prefsRepo.saveHomeShortcuts(persisted.homeShortcuts.filterNot { it.id == shortcutItemId })
            showStatus("Created folder \"$trimmed\"")
        }
    }

    /** Creates a folder that lives in the given dock slot, replacing whatever was there. */
    fun createDockFolder(pageIndex: Int, slotIndex: Int, name: String, initialPackages: List<String> = emptyList()) {
        val trimmed = name.trim().ifBlank { "Folder" }
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val folder = HomeFolderItem(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                packageNames = initialPackages.distinct(),
                inDock = true
            )
            val previous = persisted.dockPages.getOrNull(pageIndex)?.slots?.getOrNull(slotIndex)
            prefsRepo.saveHomeFolders(
                releaseDockFolder(persisted.homeFolders, persisted.homeShortcuts, previous) + folder
            )
            prefsRepo.saveDockPages(
                withDockSlot(persisted.dockPages, pageIndex, slotIndex, DockPage.folderSlot(folder.id))
            )
            showStatus("Created folder \"$trimmed\" in Dock")
        }
    }

    /** Moves a dock app into an existing folder and clears its dock slot. */
    fun moveDockAppIntoFolder(pageIndex: Int, slotIndex: Int, folderId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val packageName = persisted.dockPages.getOrNull(pageIndex)?.slots?.getOrNull(slotIndex)
                ?.takeIf { DockPage.folderIdOf(it) == null } ?: return@launch
            val target = persisted.homeFolders.firstOrNull { it.id == folderId } ?: return@launch
            prefsRepo.saveHomeFolders(
                persisted.homeFolders.map { folder ->
                    if (folder.id == folderId && packageName !in folder.packageNames) {
                        folder.copy(packageNames = folder.packageNames + packageName)
                    } else {
                        folder
                    }
                }
            )
            prefsRepo.saveDockPages(withDockSlot(persisted.dockPages, pageIndex, slotIndex, null))
            showStatus("Moved to \"${target.name}\"")
        }
    }

    /** Applies a home/dock drag and drop as one change to home items, folders and dock. */
    fun applyHomeDrop(source: DragSource, target: DropTarget) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val before = HomeLayout(persisted.homeShortcuts, persisted.homeFolders, persisted.dockPages)
            val labels = uiState.value.allApps.associate { it.packageName to it.label }
            val after = HomeLayoutOps.applyDrop(
                layout = before,
                source = source,
                target = target,
                labelOf = { pkg -> labels[pkg] ?: pkg },
                dockColumns = uiState.value.settings.dockColumns.coerceIn(4, 7),
                newId = { UUID.randomUUID().toString() }
            ) ?: return@launch
            if (after.folders != before.folders) prefsRepo.saveHomeFolders(after.folders)
            if (after.shortcuts != before.shortcuts) prefsRepo.saveHomeShortcuts(after.shortcuts)
            if (after.dockPages != before.dockPages) prefsRepo.saveDockPages(after.dockPages)
            val grownFolder = after.folders.firstOrNull { folder ->
                val old = before.folders.firstOrNull { it.id == folder.id }
                old != null && folder.packageNames.size > old.packageNames.size
            }
            when {
                after.folders.size > before.folders.size -> showStatus("Created folder")
                grownFolder != null -> showStatus("Moved to \"${grownFolder.name}\"")
            }
        }
    }

    /** Puts a home folder into the first free dock slot, preferring [preferredPage]. */
    fun moveHomeFolderToDock(folderId: String, preferredPage: Int = 0) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val cols = uiState.value.settings.dockColumns.coerceIn(4, 7)
            val pages = persisted.dockPages.ifEmpty { listOf(DockPage()) }
            val pageOrder = listOf(preferredPage) + pages.indices.filter { it != preferredPage }
            val free = pageOrder.firstNotNullOfOrNull { page ->
                val slots = pages.getOrNull(page)?.slots.orEmpty()
                (0 until cols).firstOrNull { slots.getOrNull(it) == null }?.let { page to it }
            }
            if (free == null) {
                showStatus("Dock is full")
                return@launch
            }
            applyHomeDrop(DragSource.HomeFolder(folderId), DropTarget.DockSlot(free.first, free.second))
            showStatus("Moved folder to Dock")
        }
    }

    /** Takes a dock folder out of the dock and places it on the home canvas. */
    fun moveDockFolderToHome(folderId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val slotValue = DockPage.folderSlot(folderId)
            prefsRepo.saveHomeFolders(
                releaseDockFolder(persisted.homeFolders, persisted.homeShortcuts, slotValue)
            )
            prefsRepo.saveDockPages(
                persisted.dockPages.map { page -> DockPage(page.slots.map { if (it == slotValue) null else it }) }
            )
            showStatus("Moved folder to Home")
        }
    }

    /**
     * When a dock slot that held a folder gets a new value, the folder is kept by placing it on
     * the home canvas instead of silently dropping it.
     */
    private fun releaseDockFolder(
        folders: List<HomeFolderItem>,
        shortcuts: List<HomeShortcutItem>,
        previousSlotValue: String?
    ): List<HomeFolderItem> {
        val folderId = DockPage.folderIdOf(previousSlotValue) ?: return folders
        val (col, row) = nextHomeTilePosition(occupiedHomeTiles(shortcuts, folders))
        return folders.map { folder ->
            if (folder.id == folderId) folder.copy(inDock = false, col = col, row = row).clamped() else folder
        }
    }

    private fun withDockSlot(
        currentPages: List<DockPage>,
        pageIndex: Int,
        slotIndex: Int,
        value: String?
    ): List<DockPage> {
        val cols = maxOf(uiState.value.settings.dockColumns.coerceIn(4, 7), slotIndex + 1)
        val pages = currentPages.toMutableList()
        while (pages.size <= pageIndex) {
            pages.add(DockPage(List(cols) { null }))
        }
        val slots = pages[pageIndex].slots.toMutableList()
        while (slots.size < cols) slots.add(null)
        slots[slotIndex] = value
        pages[pageIndex] = DockPage(slots)
        return pages
    }

    fun addAppToHomeFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            val existing = prefsRepo.current().homeFolders
            val target = existing.firstOrNull { it.id == folderId } ?: return@launch
            val updated = existing.map { folder ->
                if (folder.id == folderId && packageName !in folder.packageNames) {
                    folder.copy(packageNames = folder.packageNames + packageName)
                } else {
                    folder
                }
            }
            prefsRepo.saveHomeFolders(updated)
            showStatus("Added to \"${target.name}\"")
        }
    }

    fun removeAppFromHomeFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            val existing = prefsRepo.current().homeFolders
            val updated = existing.map { folder ->
                if (folder.id == folderId) {
                    folder.copy(packageNames = folder.packageNames.filterNot { it == packageName })
                } else {
                    folder
                }
            }
            prefsRepo.saveHomeFolders(updated)
        }
    }

    fun reorderHomeFolderApp(folderId: String, fromPackage: String, toPackage: String) {
        if (fromPackage == toPackage) return
        viewModelScope.launch {
            val existing = prefsRepo.current().homeFolders
            prefsRepo.saveHomeFolders(
                existing.map { if (it.id == folderId) it.withMovedPackage(fromPackage, toPackage) else it }
            )
        }
    }

    fun sortHomeFolderApps(folderId: String, descending: Boolean = false) {
        viewModelScope.launch {
            val existing = prefsRepo.current().homeFolders
            val target = existing.firstOrNull { it.id == folderId } ?: return@launch
            val labelsByPkg = uiState.value.allApps.associate { it.packageName to it.label }
            prefsRepo.saveHomeFolders(
                existing.map { folder ->
                    if (folder.id == folderId) {
                        folder.withSortedPackages(labelOf = { labelsByPkg[it] }, descending = descending)
                    } else {
                        folder
                    }
                }
            )
            showStatus("Sorted \"${target.name}\" ${if (descending) "Z-A" else "A-Z"}")
        }
    }

    private fun nextHomeTilePosition(occupied: List<Pair<Int, Int>>): Pair<Int, Int> {
        val candidateCols = listOf(1, 6, 11, 16, 20)
        val candidateRows = listOf(29, 23, 17, 11, 5)
        for (r in candidateRows) {
            for (c in candidateCols) {
                val overlaps = occupied.any { (oc, or) ->
                    kotlin.math.abs(oc - c) < HomeShortcutItem.COL_SPAN &&
                        kotlin.math.abs(or - r) < HomeShortcutItem.ROW_SPAN
                }
                if (!overlaps) return c to r
            }
        }
        return 2 to 29
    }

    fun renameFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = prefsRepo.current().drawerFolders
            val updated = existing.map { if (it.id == folderId) it.copy(name = trimmed) else it }
            prefsRepo.saveDrawerFolders(updated)
            showStatus("Renamed folder to \"$trimmed\"")
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val updatedFolders = persisted.drawerFolders.filterNot { it.id == folderId }
            prefsRepo.saveDrawerFolders(updatedFolders)
            val folderKey = "${DrawerFolder.FOLDER_KEY_PREFIX}$folderId"
            val updatedOrders = persisted.customCategoryOrder.mapValues { (_, list) ->
                list.filterNot { it == folderKey }
            }
            prefsRepo.saveCustomCategoryOrder(updatedOrders)
            showStatus("Folder deleted")
        }
    }

    fun addAppToFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val targetFolder = persisted.drawerFolders.firstOrNull { it.id == folderId } ?: return@launch
            val updated = persisted.drawerFolders.map { folder ->
                val withoutPkg = folder.packageNames.filterNot { it == packageName }
                if (folder.id == folderId) {
                    folder.copy(packageNames = withoutPkg + packageName)
                } else {
                    folder.copy(packageNames = withoutPkg)
                }
            }
            prefsRepo.saveDrawerFolders(updated)
            val targetCatId = targetFolder.categoryId
            val app = uiState.value.resolveApp(packageName)
            if (app != null && app.categoryId != targetCatId) {
                prefsRepo.setCategoryOverrideId(packageName, targetCatId)
            }
            showStatus("Added to \"${targetFolder.name}\"")
        }
    }

    fun removeAppFromFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            val existing = prefsRepo.current().drawerFolders
            val updated = existing.map { folder ->
                if (folder.id == folderId) {
                    folder.copy(packageNames = folder.packageNames.filterNot { it == packageName })
                } else {
                    folder
                }
            }
            prefsRepo.saveDrawerFolders(updated)
            showStatus("Removed from folder")
        }
    }

    fun reorderFolderApp(folderId: String, fromPackage: String, toPackage: String) {
        if (fromPackage == toPackage) return
        viewModelScope.launch {
            val existing = prefsRepo.current().drawerFolders
            val updated = existing.map { folder ->
                if (folder.id == folderId) folder.withMovedPackage(fromPackage, toPackage) else folder
            }
            prefsRepo.saveDrawerFolders(updated)
        }
    }

    fun sortFolderApps(folderId: String, descending: Boolean = false) {
        viewModelScope.launch {
            val existing = prefsRepo.current().drawerFolders
            val target = existing.firstOrNull { it.id == folderId } ?: return@launch
            val labelsByPkg = rawApps.value.associate { it.packageName to it.label }
            val updated = existing.map { folder ->
                if (folder.id == folderId) {
                    folder.withSortedPackages(labelOf = { labelsByPkg[it] }, descending = descending)
                } else {
                    folder
                }
            }
            prefsRepo.saveDrawerFolders(updated)
            val orderLabel = if (descending) "Z-A" else "A-Z"
            showStatus("Sorted \"${target.name}\" $orderLabel")
        }
    }

    fun moveFolderToCategory(folderId: String, category: AppCategory) {
        viewModelScope.launch {
            val existing = prefsRepo.current().drawerFolders
            val folder = existing.firstOrNull { it.id == folderId } ?: return@launch
            val updated = existing.map {
                if (it.id == folderId) it.copy(categoryId = category.id) else it
            }
            prefsRepo.saveDrawerFolders(updated)
            folder.packageNames.forEach { pkg ->
                prefsRepo.setCategoryOverride(pkg, category)
            }
            showStatus("Moved folder to ${category.label}")
        }
    }

    fun enableCustomOrderForCategory(category: AppCategory) {
        enableCustomOrderForCategoryId(category.id)
    }

    fun enableCustomOrderForCategoryId(categoryId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            if (persisted.customCategoryOrder.containsKey(categoryId)) return@launch
            val currentKeys = uiState.value.drawerEntriesByCategoryId[categoryId]
                .orEmpty()
                .map { it.orderKey }
            val updated = persisted.customCategoryOrder + (categoryId to currentKeys)
            prefsRepo.saveCustomCategoryOrder(updated)
        }
    }

    fun reorderCategoryEntry(category: AppCategory, fromKey: String, toKey: String) {
        reorderCategoryEntryById(category.id, fromKey, toKey)
    }

    fun reorderCategoryEntryById(categoryId: String, fromKey: String, toKey: String) {
        if (fromKey == toKey) return
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val currentKeys = uiState.value.drawerEntriesByCategoryId[categoryId]
                .orEmpty()
                .map { it.orderKey }
                .toMutableList()
            val fromIndex = currentKeys.indexOf(fromKey)
            val toIndex = currentKeys.indexOf(toKey)
            if (fromIndex < 0 || toIndex < 0) return@launch
            val moved = currentKeys.removeAt(fromIndex)
            currentKeys.add(toIndex, moved)
            val updated = persisted.customCategoryOrder + (categoryId to currentKeys)
            prefsRepo.saveCustomCategoryOrder(updated)
        }
    }

    fun resetCategoryToAutoSort(category: AppCategory) {
        resetCategoryToAutoSortById(category.id)
    }

    fun resetCategoryToAutoSortById(categoryId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val updated = persisted.customCategoryOrder - categoryId
            prefsRepo.saveCustomCategoryOrder(updated)
            val label = uiState.value.settings.allDrawerCategories
                .firstOrNull { it.id == categoryId }?.label ?: "Category"
            showStatus("$label sorted A-Z")
        }
    }

    fun handleGesture(action: GestureAction, targetPackage: String? = null) {
        when (action) {
            GestureAction.EXPAND_NOTIFICATIONS -> appRepository.expandNotificationsPanel()
            GestureAction.OPEN_SEARCH -> openDrawer(focusSearch = true)
            GestureAction.OPEN_DRAWER -> openDrawer(focusSearch = false)
            GestureAction.OPEN_SETTINGS -> openSettings()
            GestureAction.OPEN_APP -> {
                val isHidden = targetPackage != null && uiState.value.hiddenApps.any { it.packageName == targetPackage }
                val app = if (isHidden) null else uiState.value.resolveApp(targetPackage)
                if (app != null) {
                    launchApp(app)
                } else {
                    showStatus("Choose an app for this gesture in Settings")
                }
            }
            GestureAction.NONE -> Unit
        }
    }

    fun moveAppToCategory(packageName: String, category: AppCategory) {
        moveAppToCategoryId(packageName, category.id)
    }

    fun moveAppToCategoryId(packageName: String, categoryId: String) {
        viewModelScope.launch {
            prefsRepo.setCategoryOverrideId(packageName, categoryId)
            val label = uiState.value.settings.allDrawerCategories
                .firstOrNull { it.id == categoryId }?.label ?: categoryId
            showStatus("Moved to $label")
        }
    }

    fun setAppCustomLabel(packageName: String, customLabel: String?) {
        viewModelScope.launch {
            prefsRepo.setAppLabelOverride(packageName, customLabel)
            val cleaned = customLabel?.trim()
            if (cleaned.isNullOrEmpty()) {
                showStatus("Restored default app name")
            } else {
                showStatus("Renamed to \"$cleaned\"")
            }
        }
    }

    fun setAppCustomIcon(packageName: String, customIcon: CustomIconOverride?) {
        viewModelScope.launch {
            prefsRepo.setAppIconOverride(packageName, customIcon)
            // Drop pictures no icon uses any more (replaced, removed, or picked then cancelled).
            val inUse = prefsRepo.current().appIconOverrides.values.mapNotNull { it.imageFile }.toSet()
            withContext(Dispatchers.IO) { CustomIconImageStore.prune(getApplication(), inUse) }
            if (customIcon == null) {
                showStatus("Restored default icon")
            } else {
                showStatus("Updated app icon")
            }
        }
    }

    fun addCustomCategory(label: String, iconKey: String) {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return
        val newId = "custom_${UUID.randomUUID().toString().take(8)}"
        val newCategory = DrawerCategory(
            id = newId,
            label = trimmed,
            shortLabel = trimmed.take(8),
            iconKey = iconKey,
            isCustom = true
        )
        viewModelScope.launch {
            prefsRepo.updateSettings { current ->
                current.copy(customCategories = current.customCategories + newCategory)
            }
            selectedCategoryId.value = newId
            showStatus("Added category \"$trimmed\"")
        }
    }

    fun renameCategory(categoryId: String, newLabel: String) {
        val trimmed = newLabel.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            prefsRepo.updateSettings { current ->
                val updatedCustom = current.customCategories.map { cat ->
                    if (cat.id == categoryId) cat.copy(label = trimmed, shortLabel = trimmed.take(8)) else cat
                }
                current.copy(
                    customCategories = updatedCustom,
                    categoryRenames = current.categoryRenames + (categoryId to trimmed)
                )
            }
            showStatus("Renamed category to \"$trimmed\"")
        }
    }

    fun setCategoryIcon(categoryId: String, iconKey: String) {
        viewModelScope.launch {
            prefsRepo.updateSettings { current ->
                val updatedCustom = current.customCategories.map { cat ->
                    if (cat.id == categoryId) cat.copy(iconKey = iconKey) else cat
                }
                current.copy(
                    customCategories = updatedCustom,
                    categoryIconOverrides = current.categoryIconOverrides + (categoryId to iconKey)
                )
            }
            showStatus("Updated category icon")
        }
    }

    fun removeCustomCategory(categoryId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            prefsRepo.updateSettings { current ->
                current.copy(
                    customCategories = current.customCategories.filterNot { it.id == categoryId },
                    hiddenCategoryIds = current.hiddenCategoryIds - categoryId,
                    categoryRenames = current.categoryRenames - categoryId,
                    categoryIconOverrides = current.categoryIconOverrides - categoryId
                )
            }
            prefsRepo.removeCategoryOverridesFor(categoryId)
            val remainingFolders = persisted.drawerFolders.filterNot { it.categoryId == categoryId }
            if (remainingFolders.size != persisted.drawerFolders.size) {
                prefsRepo.saveDrawerFolders(remainingFolders)
            }
            if (persisted.customCategoryOrder.containsKey(categoryId)) {
                prefsRepo.saveCustomCategoryOrder(persisted.customCategoryOrder - categoryId)
            }
            if (selectedCategoryId.value == categoryId) {
                selectedCategoryId.value = AppCategory.COMMUNICATION.id
            }
            showStatus("Removed custom category")
        }
    }

    fun resetCategories() {
        viewModelScope.launch {
            prefsRepo.resetCategoryOverrides()
            refreshApps()
            showStatus("Auto-categories restored")
        }
    }

    fun pinAppToDock(packageName: String, pageIndex: Int) {
        viewModelScope.launch {
            val cols = uiState.value.settings.dockColumns.coerceIn(4, 7)
            val pages = uiState.value.dockPages.toMutableList()
            while (pages.size <= pageIndex) {
                pages.add(DockPage(List(cols) { null }))
            }
            val slots = pages[pageIndex].slots.toMutableList()
            while (slots.size < cols) slots.add(null)
            val existingIdx = slots.indexOf(packageName)
            if (existingIdx in 0 until cols) {
                showStatus("Already on Dock Page ${pageIndex + 1}")
                return@launch
            }
            if (existingIdx >= cols) {
                slots[existingIdx] = null
            }
            val emptyIdx = (0 until cols).firstOrNull { slots[it] == null } ?: -1
            if (emptyIdx >= 0) {
                slots[emptyIdx] = packageName
            } else {
                val displaced = slots[cols - 1]
                if (DockPage.folderIdOf(displaced) != null) {
                    val persisted = prefsRepo.current()
                    prefsRepo.saveHomeFolders(
                        releaseDockFolder(persisted.homeFolders, persisted.homeShortcuts, displaced)
                    )
                }
                slots[cols - 1] = packageName
            }
            pages[pageIndex] = DockPage(slots)
            prefsRepo.saveDockPages(pages)
            showStatus("Pinned to Dock Page ${pageIndex + 1}")
        }
    }

    fun setDockSlot(pageIndex: Int, slotIndex: Int, packageName: String?) {
        if (slotIndex < 0) return
        viewModelScope.launch {
            val persisted = prefsRepo.current()
            val previous = persisted.dockPages.getOrNull(pageIndex)?.slots?.getOrNull(slotIndex)
            if (previous == packageName) return@launch
            if (DockPage.folderIdOf(previous) != null) {
                prefsRepo.saveHomeFolders(
                    releaseDockFolder(persisted.homeFolders, persisted.homeShortcuts, previous)
                )
                showStatus("Moved folder to Home")
            }
            prefsRepo.saveDockPages(withDockSlot(persisted.dockPages, pageIndex, slotIndex, packageName))
        }
    }

    fun hideApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.setAppHidden(packageName, true)
            // Also remove from dock if pinned there so hidden apps stay truly hidden.
            val cleanedPages = uiState.value.dockPages.map { page ->
                DockPage(page.slots.map { if (it == packageName) null else it })
            }
            prefsRepo.saveDockPages(cleanedPages)
            showStatus("Moved to Hidden Apps")
        }
    }

    fun unhideApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.setAppHidden(packageName, false)
            showStatus("Restored to App Drawer")
        }
    }

    fun setupVaultKey(rawKey: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            prefsRepo.setVaultKey(rawKey)
            isVaultUnlocked.value = true
            vaultKeyVerifiedStep.value = true
            vaultBiometricVerifiedStep.value = true
            showStatus("Hidden Apps key saved")
            onDone()
        }
    }

    fun verifyVaultKey(rawKey: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = prefsRepo.verifyVaultKey(rawKey)
            if (ok) {
                vaultKeyVerifiedStep.value = true
                val settings = uiState.value.settings
                if (!settings.requireKeyAndBiometric || !settings.biometricEnabled || vaultBiometricVerifiedStep.value) {
                    isVaultUnlocked.value = true
                }
            }
            onResult(ok)
        }
    }

    fun onBiometricAuthenticated() {
        vaultBiometricVerifiedStep.value = true
        val settings = uiState.value.settings
        if (!settings.requireKeyAndBiometric || vaultKeyVerifiedStep.value) {
            isVaultUnlocked.value = true
        }
    }

    fun lockVault() {
        isVaultUnlocked.value = false
        vaultKeyVerifiedStep.value = false
        vaultBiometricVerifiedStep.value = false
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            prefsRepo.updateSettings(transform)
        }
    }

    fun updateIconAppearance(transform: (IconAppearanceConfig) -> IconAppearanceConfig) {
        updateSettings { it.copy(iconAppearance = transform(it.iconAppearance)) }
    }

    fun showStatus(message: String) {
        statusMessage.value = message
    }

    fun clearStatus() {
        statusMessage.value = null
    }

    fun exportBackup(uri: Uri, format: BackupExportFormat = BackupExportFormat.SMART_LAUNCHER_COMPAT) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val state = prefsRepo.current()
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        LauncherBackupManager.exportBackup(state, out, format)
                    } ?: error("Unable to open destination file")
                }
            }
            result.onSuccess {
                val label = when (format) {
                    BackupExportFormat.FULL_PETAL -> "Full backup saved (.json)"
                    BackupExportFormat.SMART_LAUNCHER_COMPAT -> "Smart Launcher-compatible backup saved (.slbk)"
                }
                showStatus(label)
            }.onFailure { err ->
                CrashLogStore.log("Backup", "Export failed", err)
                showStatus("Backup failed: ${err.message ?: "unknown error"}")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val context = getApplication<Application>()
                    val state = prefsRepo.current()
                    val installed = rawApps.value.map { it.packageName }.toSet()
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        LauncherBackupManager.importBackup(context, state, installed, input)
                    } ?: error("Unable to open backup file")
                }
            }
            result.onSuccess { restored ->
                prefsRepo.applyBackupPayload(restored.payload)
                refreshApps()
                showStatus(restored.summary)
            }.onFailure { err ->
                CrashLogStore.log("Backup", "Import failed", err)
                showStatus("Restore failed: ${err.message ?: "unsupported file"}")
            }
        }
    }
}
