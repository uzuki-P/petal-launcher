package dev.uzukip.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.uzukip.launcher.model.AppCategory
import dev.uzukip.launcher.model.CustomIconOverride
import dev.uzukip.launcher.model.DockPage
import dev.uzukip.launcher.model.DrawerFolder
import dev.uzukip.launcher.model.HomeFolderItem
import dev.uzukip.launcher.model.HomeShortcutItem
import dev.uzukip.launcher.model.HomeWidgetItem
import dev.uzukip.launcher.model.LauncherSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "petal_launcher_prefs"
)

data class PersistedLauncherState(
    val settings: LauncherSettings = LauncherSettings(),
    val dockPages: List<DockPage> = listOf(DockPage(), DockPage()),
    val homeWidgets: List<HomeWidgetItem> = emptyList(),
    val homeShortcuts: List<HomeShortcutItem> = emptyList(),
    val homeFolders: List<HomeFolderItem> = emptyList(),
    val drawerFolders: List<DrawerFolder> = emptyList(),
    val customCategoryOrder: Map<String, List<String>> = emptyMap(),
    val categoryOverrides: Map<String, String> = emptyMap(),
    val appLabelOverrides: Map<String, String> = emptyMap(),
    val appIconOverrides: Map<String, CustomIconOverride> = emptyMap(),
    val hiddenPackages: Set<String> = emptySet(),
    val vaultKeySalt: String = "",
    val vaultKeyHash: String = "",
    val dockSeeded: Boolean = false
) {
    val isVaultConfigured: Boolean
        get() = vaultKeySalt.isNotBlank() && vaultKeyHash.isNotBlank()
}

class LauncherPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SETTINGS = stringPreferencesKey("settings_json")
        val DOCK_PAGES = stringPreferencesKey("dock_pages_json")
        val HOME_WIDGETS = stringPreferencesKey("home_widgets_json")
        val HOME_SHORTCUTS = stringPreferencesKey("home_shortcuts_json")
        val HOME_FOLDERS = stringPreferencesKey("home_folders_json")
        val DRAWER_FOLDERS = stringPreferencesKey("drawer_folders_json")
        val CUSTOM_CATEGORY_ORDER = stringPreferencesKey("custom_category_order_json")
        val CATEGORY_OVERRIDES = stringPreferencesKey("category_overrides_json")
        val APP_LABEL_OVERRIDES = stringPreferencesKey("app_label_overrides_json")
        val APP_ICON_OVERRIDES = stringPreferencesKey("app_icon_overrides_json")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val VAULT_SALT = stringPreferencesKey("vault_key_salt")
        val VAULT_HASH = stringPreferencesKey("vault_key_hash")
        val DOCK_SEEDED = stringPreferencesKey("dock_seeded")
    }

    val stateFlow: Flow<PersistedLauncherState> = context.launcherDataStore.data.map { prefs ->
        val settings = prefs[Keys.SETTINGS]?.let { raw ->
            runCatching { json.decodeFromString<LauncherSettings>(raw) }.getOrNull()
        } ?: LauncherSettings()

        val dockPages = prefs[Keys.DOCK_PAGES]?.let { raw ->
            runCatching { json.decodeFromString<List<DockPage>>(raw) }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: listOf(DockPage(), DockPage())

        val homeWidgets = prefs[Keys.HOME_WIDGETS]?.let { raw ->
            runCatching { json.decodeFromString<List<HomeWidgetItem>>(raw) }.getOrNull()
        }?.map { it.clamped() } ?: emptyList()

        val homeShortcuts = prefs[Keys.HOME_SHORTCUTS]?.let { raw ->
            runCatching { json.decodeFromString<List<HomeShortcutItem>>(raw) }.getOrNull()
        }?.map { it.clamped() } ?: emptyList()

        val homeFolders = prefs[Keys.HOME_FOLDERS]?.let { raw ->
            runCatching { json.decodeFromString<List<HomeFolderItem>>(raw) }.getOrNull()
        }?.map { it.clamped() } ?: emptyList()

        val drawerFolders = prefs[Keys.DRAWER_FOLDERS]?.let { raw ->
            runCatching { json.decodeFromString<List<DrawerFolder>>(raw) }.getOrNull()
        } ?: emptyList()

        val customCategoryOrder = prefs[Keys.CUSTOM_CATEGORY_ORDER]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, List<String>>>(raw) }.getOrNull()
        } ?: emptyMap()

        val overrides = prefs[Keys.CATEGORY_OVERRIDES]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
        } ?: emptyMap()

        val appLabelOverrides = prefs[Keys.APP_LABEL_OVERRIDES]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
        } ?: emptyMap()

        val appIconOverrides = prefs[Keys.APP_ICON_OVERRIDES]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, CustomIconOverride>>(raw) }.getOrNull()
        } ?: emptyMap()

        PersistedLauncherState(
            settings = settings,
            dockPages = dockPages,
            homeWidgets = homeWidgets,
            homeShortcuts = homeShortcuts,
            homeFolders = homeFolders,
            drawerFolders = drawerFolders,
            customCategoryOrder = customCategoryOrder,
            categoryOverrides = overrides,
            appLabelOverrides = appLabelOverrides,
            appIconOverrides = appIconOverrides,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            vaultKeySalt = prefs[Keys.VAULT_SALT] ?: "",
            vaultKeyHash = prefs[Keys.VAULT_HASH] ?: "",
            dockSeeded = prefs[Keys.DOCK_SEEDED] == "true"
        )
    }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]?.let { raw ->
                runCatching { json.decodeFromString<LauncherSettings>(raw) }.getOrNull()
            } ?: LauncherSettings()
            prefs[Keys.SETTINGS] = json.encodeToString(transform(current))
        }
    }

    suspend fun saveDockPages(pages: List<DockPage>, markSeeded: Boolean = true) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DOCK_PAGES] = json.encodeToString(pages)
            if (markSeeded) {
                prefs[Keys.DOCK_SEEDED] = "true"
            }
        }
    }

    suspend fun saveHomeWidgets(widgets: List<HomeWidgetItem>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HOME_WIDGETS] = json.encodeToString(widgets.map { it.clamped() })
        }
    }

    suspend fun saveHomeShortcuts(shortcuts: List<HomeShortcutItem>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HOME_SHORTCUTS] = json.encodeToString(shortcuts.map { it.clamped() })
        }
    }

    suspend fun saveHomeFolders(folders: List<HomeFolderItem>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.HOME_FOLDERS] = json.encodeToString(folders.map { it.clamped() })
        }
    }

    suspend fun saveDrawerFolders(folders: List<DrawerFolder>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.DRAWER_FOLDERS] = json.encodeToString(folders)
        }
    }

    suspend fun saveCustomCategoryOrder(orderMap: Map<String, List<String>>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_CATEGORY_ORDER] = json.encodeToString(orderMap)
        }
    }

    suspend fun setCategoryOverride(packageName: String, category: AppCategory?) {
        setCategoryOverrideId(packageName, category?.id)
    }

    suspend fun setCategoryOverrideId(packageName: String, categoryId: String?) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.CATEGORY_OVERRIDES]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            if (categoryId.isNullOrBlank()) {
                current.remove(packageName)
            } else {
                current[packageName] = categoryId
            }
            prefs[Keys.CATEGORY_OVERRIDES] = json.encodeToString(current)
        }
    }

    suspend fun removeCategoryOverridesFor(categoryId: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.CATEGORY_OVERRIDES]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
            }?.filterValues { it != categoryId } ?: emptyMap()
            prefs[Keys.CATEGORY_OVERRIDES] = json.encodeToString(current)
        }
    }

    suspend fun setAppLabelOverride(packageName: String, customLabel: String?) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.APP_LABEL_OVERRIDES]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            val cleaned = customLabel?.trim()
            if (cleaned.isNullOrEmpty()) {
                current.remove(packageName)
            } else {
                current[packageName] = cleaned
            }
            prefs[Keys.APP_LABEL_OVERRIDES] = json.encodeToString(current)
        }
    }

    suspend fun setAppIconOverride(packageName: String, override: CustomIconOverride?) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.APP_ICON_OVERRIDES]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, CustomIconOverride>>(raw) }.getOrNull()
            }?.toMutableMap() ?: mutableMapOf()
            if (override == null) {
                current.remove(packageName)
            } else {
                current[packageName] = override
            }
            prefs[Keys.APP_ICON_OVERRIDES] = json.encodeToString(current)
        }
    }

    suspend fun resetCategoryOverrides() {
        context.launcherDataStore.edit { prefs ->
            prefs.remove(Keys.CATEGORY_OVERRIDES)
        }
    }

    suspend fun setAppHidden(packageName: String, hidden: Boolean) {
        context.launcherDataStore.edit { prefs ->
            val updated = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            if (hidden) updated.add(packageName) else updated.remove(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = updated
        }
    }

    suspend fun setVaultKey(rawKey: String) {
        val salt = SecurityHelper.generateSalt()
        val hash = SecurityHelper.hashKey(rawKey, salt)
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.VAULT_SALT] = salt
            prefs[Keys.VAULT_HASH] = hash
        }
    }

    suspend fun verifyVaultKey(rawKey: String): Boolean {
        val current = stateFlow.first()
        return SecurityHelper.verifyKey(rawKey, current.vaultKeySalt, current.vaultKeyHash)
    }

    suspend fun applyBackupPayload(payload: PetalBackupPayload) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.SETTINGS] = json.encodeToString(payload.settings)
            if (payload.dockPages.isNotEmpty()) {
                prefs[Keys.DOCK_PAGES] = json.encodeToString(payload.dockPages)
                prefs[Keys.DOCK_SEEDED] = "true"
            }
            prefs[Keys.HOME_SHORTCUTS] = json.encodeToString(payload.homeShortcuts.map { it.clamped() })
            prefs[Keys.HOME_FOLDERS] = json.encodeToString(payload.homeFolders.map { it.clamped() })
            prefs[Keys.DRAWER_FOLDERS] = json.encodeToString(payload.drawerFolders)
            prefs[Keys.CUSTOM_CATEGORY_ORDER] = json.encodeToString(payload.customCategoryOrder)
            prefs[Keys.CATEGORY_OVERRIDES] = json.encodeToString(payload.categoryOverrides)
            prefs[Keys.APP_LABEL_OVERRIDES] = json.encodeToString(payload.appLabelOverrides)
            prefs[Keys.APP_ICON_OVERRIDES] = json.encodeToString(payload.appIconOverrides)
            prefs[Keys.HIDDEN_PACKAGES] = payload.hiddenPackages.toSet()
        }
    }
}
