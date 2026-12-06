package dev.uzukip.launcher.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.AppShortcutItem
import dev.uzukip.launcher.data.LauncherBackupManager
import dev.uzukip.launcher.data.LauncherPreferencesRepository
import dev.uzukip.launcher.data.PersistedLauncherState
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.DrawerGridEntry
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.IconAppearanceConfig
import dev.uzukip.launcher.model.LauncherOverlay
import dev.uzukip.launcher.model.LauncherSettings
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LauncherUiState(
    val isLoading: Boolean = true,
    val allApps: List<AppInfo> = emptyList(),
    val visibleAppsByCategory: Map<AppCategory, List<AppInfo>> = emptyMap(),
    val drawerEntriesByCategory: Map<AppCategory, List<DrawerGridEntry>> = emptyMap(),
    val allDrawerEntries: List<DrawerGridEntry> = emptyList(),
    val drawerFolders: List<DrawerFolder> = emptyList(),
    val customOrderedCategories: Set<AppCategory> = emptySet(),
    val hiddenApps: List<AppInfo> = emptyList(),
    val dockPages: List<DockPage> = listOf(DockPage(), DockPage()),
    val homeWidgets: List<HomeWidgetItem> = emptyList(),
    val homeShortcuts: List<HomeShortcutItem> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val activeOverlay: LauncherOverlay = LauncherOverlay.NONE,
    val selectedCategory: AppCategory = AppCategory.COMMUNICATION,
    val searchQuery: String = "",
    val focusSearchOnOpen: Boolean = false,
    val isVaultConfigured: Boolean = false,
    val isVaultUnlocked: Boolean = false,
    val vaultKeyVerifiedStep: Boolean = false,
    val vaultBiometricVerifiedStep: Boolean = false,
    val statusMessage: String? = null
) {
    val searchResults: List<AppInfo>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return emptyList()
            val hiddenSet = hiddenApps.map { it.packageName }.toSet()
            return allApps
                .asSequence()
                .filter { it.packageName !in hiddenSet }
                .filter {
                    it.label.lowercase().contains(q) ||
                        it.packageName.lowercase().contains(q) ||
                        it.category.label.lowercase().contains(q)
                }
                .sortedWith(
                    compareByDescending<AppInfo> { it.label.lowercase().startsWith(q) }
                        .thenBy { it.label.lowercase() }
                )
                .toList()
        }

    fun resolveApp(packageName: String?): AppInfo? {
        if (packageName.isNullOrBlank()) return null
        return allApps.firstOrNull { it.packageName == packageName }
    }
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val appRepository = AppRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)

    private val rawApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val activeOverlay = MutableStateFlow(LauncherOverlay.NONE)
    private val selectedCategory = MutableStateFlow(AppCategory.COMMUNICATION)
    private val searchQuery = MutableStateFlow("")
    private val focusSearchOnOpen = MutableStateFlow(false)
    private val isVaultUnlocked = MutableStateFlow(false)
    private val vaultKeyVerifiedStep = MutableStateFlow(false)
    private val vaultBiometricVerifiedStep = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow<String?>(null)

    private data class EphemeralState(
        val activeOverlay: LauncherOverlay,
        val selectedCategory: AppCategory,
        val searchQuery: String,
        val focusSearchOnOpen: Boolean,
        val isVaultUnlocked: Boolean,
        val vaultKeyVerifiedStep: Boolean,
        val vaultBiometricVerifiedStep: Boolean,
        val statusMessage: String?
    )

    private val ephemeralFlow = combine(
        combine(activeOverlay, selectedCategory, searchQuery, focusSearchOnOpen) { a, b, c, d ->
            listOf<Any?>(a, b, c, d)
        },
        combine(isVaultUnlocked, vaultKeyVerifiedStep, vaultBiometricVerifiedStep, statusMessage) { a, b, c, d ->
            listOf<Any?>(a, b, c, d)
        }
    ) { first, second ->
        EphemeralState(
            activeOverlay = first[0] as LauncherOverlay,
            selectedCategory = first[1] as AppCategory,
            searchQuery = first[2] as String,
            focusSearchOnOpen = first[3] as Boolean,
            isVaultUnlocked = second[0] as Boolean,
            vaultKeyVerifiedStep = second[1] as Boolean,
            vaultBiometricVerifiedStep = second[2] as Boolean,
            statusMessage = second[3] as String?
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        isLoading,
        rawApps,
        prefsRepo.stateFlow,
        ephemeralFlow
    ) { loading, apps, persisted, ephemeral ->
        buildUiState(loading, apps, persisted, ephemeral)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    init {
        viewModelScope.launch {
            val persisted = prefsRepo.stateFlow.first()
            AppCategory.fromId(persisted.settings.lastCategoryId)?.let {
                selectedCategory.value = it
            }
            refreshApps()
        }
    }

    private fun buildUiState(
        loading: Boolean,
        apps: List<AppInfo>,
        persisted: PersistedLauncherState,
        ephemeral: EphemeralState
    ): LauncherUiState {
        val recategorized = apps.map { app ->
            val override = persisted.categoryOverrides[app.packageName]
            if (override != null && override != app.category) app.copy(category = override) else app
        }
        val hiddenSet = persisted.hiddenPackages
        val visible = recategorized.filter { it.packageName !in hiddenSet }
        val hidden = recategorized.filter { it.packageName in hiddenSet }

        val byCategory = AppCategory.entries.associateWith { cat ->
            visible.filter { it.category == cat }.sortedBy { it.label.lowercase() }
        }
        val visibleByPkg = visible.associateBy { it.packageName }
        val customOrderedCategories = persisted.customCategoryOrder.keys
            .mapNotNull { AppCategory.fromId(it) }
            .toSet()

        val entriesByCategory = AppCategory.entries.associateWith { cat ->
            val catApps = byCategory[cat].orEmpty()
            val catFolders = persisted.drawerFolders
                .filter { it.categoryId == cat.id }
                .map { folder ->
                    val folderApps = folder.packageNames
                        .mapNotNull { visibleByPkg[it] }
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

            val customOrder = persisted.customCategoryOrder[cat.id]
            if (customOrder == null) {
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
        }

        val allFolders = persisted.drawerFolders.map { folder ->
            val folderApps = folder.packageNames.mapNotNull { visibleByPkg[it] }
            DrawerGridEntry.FolderEntry(folder = folder, apps = folderApps)
        }
        val allFolderedPackages = allFolders
            .flatMap { entry -> entry.apps.map { it.packageName } }
            .toSet()
        val allLooseApps = visible
            .filterNot { it.packageName in allFolderedPackages }
            .sortedBy { it.label.lowercase() }
            .map { DrawerGridEntry.AppEntry(it) }
        val allDrawerEntries: List<DrawerGridEntry> =
            allFolders.sortedBy { it.folder.name.lowercase() } + allLooseApps

        val visibleCategories = persisted.settings.visibleCategories
        val effectiveSelectedCategory = if (ephemeral.selectedCategory in visibleCategories) {
            ephemeral.selectedCategory
        } else {
            visibleCategories.first()
        }

        return LauncherUiState(
            isLoading = loading,
            allApps = recategorized,
            visibleAppsByCategory = byCategory,
            drawerEntriesByCategory = entriesByCategory,
            allDrawerEntries = allDrawerEntries,
            drawerFolders = persisted.drawerFolders,
            customOrderedCategories = customOrderedCategories,
            hiddenApps = hidden,
            dockPages = persisted.dockPages,
            homeWidgets = persisted.homeWidgets,
            homeShortcuts = persisted.homeShortcuts.filterNot { it.packageName in hiddenSet },
            settings = persisted.settings,
            activeOverlay = ephemeral.activeOverlay,
            selectedCategory = effectiveSelectedCategory,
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
            val persisted = prefsRepo.stateFlow.first()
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

    fun openDrawer(focusSearch: Boolean = false) {
        val current = uiState.value
        if (!current.settings.rememberLastCategory) {
            selectedCategory.value = AppCategory.COMMUNICATION
        }
        focusSearchOnOpen.value = focusSearch
        if (!focusSearch) searchQuery.value = ""
        activeOverlay.value = LauncherOverlay.DRAWER
    }

    fun closeOverlay() {
        activeOverlay.value = LauncherOverlay.NONE
        searchQuery.value = ""
        focusSearchOnOpen.value = false
        lockVault()
    }

    fun openSettings() {
        activeOverlay.value = LauncherOverlay.SETTINGS
    }

    fun openHiddenVault() {
        lockVault()
        activeOverlay.value = LauncherOverlay.HIDDEN_VAULT
    }

    fun selectCategory(category: AppCategory) {
        selectedCategory.value = category
        viewModelScope.launch {
            if (uiState.value.settings.rememberLastCategory) {
                prefsRepo.updateSettings { it.copy(lastCategoryId = category.id) }
            }
        }
    }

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
            val existing = prefsRepo.stateFlow.first().homeShortcuts
            val (col, row) = nextHomeShortcutPosition(existing)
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
            val existing = prefsRepo.stateFlow.first().homeShortcuts
            val (col, row) = nextHomeShortcutPosition(existing)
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
            val existing = prefsRepo.stateFlow.first().homeShortcuts
            val updated = existing.map { if (it.id == clamped.id) clamped else it }
            prefsRepo.saveHomeShortcuts(updated)
        }
    }

    fun removeHomeShortcut(shortcutItemId: String) {
        viewModelScope.launch {
            val existing = prefsRepo.stateFlow.first().homeShortcuts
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

    private fun nextHomeShortcutPosition(existing: List<HomeShortcutItem>): Pair<Int, Int> {
        val candidateCols = listOf(1, 6, 11, 16, 20)
        val candidateRows = listOf(29, 23, 17, 11, 5)
        for (r in candidateRows) {
            for (c in candidateCols) {
                val overlaps = existing.any { item ->
                    kotlin.math.abs(item.col - c) < HomeShortcutItem.COL_SPAN &&
                        kotlin.math.abs(item.row - r) < HomeShortcutItem.ROW_SPAN
                }
                if (!overlaps) return c to r
            }
        }
        return 2 to 29
    }

    fun createFolder(
        name: String,
        category: AppCategory,
        initialPackages: List<String> = emptyList()
    ) {
        val trimmed = name.trim().ifBlank { "Folder" }
        viewModelScope.launch {
            val existing = prefsRepo.stateFlow.first().drawerFolders
            val cleaned = existing.map { folder ->
                folder.copy(packageNames = folder.packageNames.filterNot { it in initialPackages })
            }
            val newFolder = DrawerFolder(
                id = UUID.randomUUID().toString(),
                name = trimmed,
                categoryId = category.id,
                packageNames = initialPackages.distinct()
            )
            prefsRepo.saveDrawerFolders(cleaned + newFolder)
            showStatus("Created folder \"$trimmed\"")
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = prefsRepo.stateFlow.first().drawerFolders
            val updated = existing.map { if (it.id == folderId) it.copy(name = trimmed) else it }
            prefsRepo.saveDrawerFolders(updated)
            showStatus("Renamed folder to \"$trimmed\"")
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            val persisted = prefsRepo.stateFlow.first()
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
            val persisted = prefsRepo.stateFlow.first()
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
            AppCategory.fromId(targetFolder.categoryId)?.let { targetCat ->
                val app = uiState.value.resolveApp(packageName)
                if (app != null && app.category != targetCat) {
                    prefsRepo.setCategoryOverride(packageName, targetCat)
                }
            }
            showStatus("Added to \"${targetFolder.name}\"")
        }
    }

    fun removeAppFromFolder(folderId: String, packageName: String) {
        viewModelScope.launch {
            val existing = prefsRepo.stateFlow.first().drawerFolders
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
            val existing = prefsRepo.stateFlow.first().drawerFolders
            val updated = existing.map { folder ->
                if (folder.id == folderId) folder.withMovedPackage(fromPackage, toPackage) else folder
            }
            prefsRepo.saveDrawerFolders(updated)
        }
    }

    fun sortFolderApps(folderId: String, descending: Boolean = false) {
        viewModelScope.launch {
            val existing = prefsRepo.stateFlow.first().drawerFolders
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
            val existing = prefsRepo.stateFlow.first().drawerFolders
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
        viewModelScope.launch {
            val persisted = prefsRepo.stateFlow.first()
            if (persisted.customCategoryOrder.containsKey(category.id)) return@launch
            val currentKeys = uiState.value.drawerEntriesByCategory[category]
                .orEmpty()
                .map { it.orderKey }
            val updated = persisted.customCategoryOrder + (category.id to currentKeys)
            prefsRepo.saveCustomCategoryOrder(updated)
        }
    }

    fun reorderCategoryEntry(category: AppCategory, fromKey: String, toKey: String) {
        if (fromKey == toKey) return
        viewModelScope.launch {
            val persisted = prefsRepo.stateFlow.first()
            val currentKeys = uiState.value.drawerEntriesByCategory[category]
                .orEmpty()
                .map { it.orderKey }
                .toMutableList()
            val fromIndex = currentKeys.indexOf(fromKey)
            val toIndex = currentKeys.indexOf(toKey)
            if (fromIndex < 0 || toIndex < 0) return@launch
            val moved = currentKeys.removeAt(fromIndex)
            currentKeys.add(toIndex, moved)
            val updated = persisted.customCategoryOrder + (category.id to currentKeys)
            prefsRepo.saveCustomCategoryOrder(updated)
        }
    }

    fun resetCategoryToAutoSort(category: AppCategory) {
        viewModelScope.launch {
            val persisted = prefsRepo.stateFlow.first()
            val updated = persisted.customCategoryOrder - category.id
            prefsRepo.saveCustomCategoryOrder(updated)
            showStatus("${category.label} sorted A–Z")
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
        viewModelScope.launch {
            prefsRepo.setCategoryOverride(packageName, category)
            showStatus("Moved to ${category.label}")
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
                slots[cols - 1] = packageName
            }
            pages[pageIndex] = DockPage(slots)
            prefsRepo.saveDockPages(pages)
            showStatus("Pinned to Dock Page ${pageIndex + 1}")
        }
    }

    fun setDockSlot(pageIndex: Int, slotIndex: Int, packageName: String?) {
        viewModelScope.launch {
            val cols = maxOf(uiState.value.settings.dockColumns.coerceIn(4, 7), slotIndex + 1)
            val pages = uiState.value.dockPages.toMutableList()
            while (pages.size <= pageIndex) {
                pages.add(DockPage(List(cols) { null }))
            }
            val slots = pages[pageIndex].slots.toMutableList()
            while (slots.size < cols) slots.add(null)
            if (slotIndex in slots.indices) {
                slots[slotIndex] = packageName
                pages[pageIndex] = DockPage(slots)
                prefsRepo.saveDockPages(pages)
            }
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

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val state = prefsRepo.stateFlow.first()
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        LauncherBackupManager.exportBackup(state, out)
                    } ?: error("Unable to open destination file")
                }
            }
            result.onSuccess {
                showStatus("Backup saved (.slbk)")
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
                    val state = prefsRepo.stateFlow.first()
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
