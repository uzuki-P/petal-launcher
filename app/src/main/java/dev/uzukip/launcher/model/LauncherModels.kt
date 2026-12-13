package dev.uzukip.launcher.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val defaultIconKey: String
) {
    COMMUNICATION("phone", "Communication", "Comms", "call"),
    INTERNET("internet", "Internet", "Web", "public"),
    GAMES("games", "Games", "Games", "games"),
    MEDIA("media", "Media", "Media", "media"),
    UTILITIES("utility", "Utilities", "Tools", "build"),
    SETTINGS("settings", "Settings", "System", "settings");

    companion object {
        fun fromId(id: String?): AppCategory? = entries.firstOrNull { it.id == id }
    }
}

@Serializable
data class DrawerCategory(
    val id: String,
    val label: String,
    val shortLabel: String = label.take(8),
    val iconKey: String = "apps",
    val isCustom: Boolean = false
)

@Serializable
data class CustomIconOverride(
    val glyphKey: String,
    val backgroundColor: Long = 0xFF3B82F6L,
    /** Picture chosen as the icon (a file in app storage); used instead of the glyph when set. */
    val imageFile: String? = null
) {
    val cacheKey: String
        get() = "${glyphKey}_${backgroundColor}_${imageFile.orEmpty()}"
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val isSystemApp: Boolean = false,
    val firstInstallTimeMs: Long = 0L,
    val defaultLabel: String = label,
    val categoryId: String = category.id,
    val customIcon: CustomIconOverride? = null
) {
    val componentKey: String
        get() = "$packageName/$activityName"

    fun isNewlyInstalled(nowMs: Long = System.currentTimeMillis()): Boolean =
        !isSystemApp && firstInstallTimeMs > 0L && (nowMs - firstInstallTimeMs) in 0L..NEW_APP_WINDOW_MS

    companion object {
        private const val NEW_APP_WINDOW_MS = 12L * 60L * 60L * 1000L
    }
}

@Serializable
enum class IconShape(val label: String) {
    FLOWER("Flower"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    SQUARE("Square"),
    TEARDROP("Teardrop"),
    LEAF("Leaf"),
    PEBBLE("Pebble"),
    VESSEL("Vessel"),
    ARCH("Arch"),
    HEXAGON("Hexagon"),
    OCTAGON("Octagon"),
    CLOVER("Clover"),
    COOKIE("Cookie"),
    DIAMOND("Diamond"),
    SHIELD("Shield")
}

@Serializable
enum class IconBackgroundMode(val label: String) {
    ADAPTIVE_ORIGINAL("Original"),
    LIQUID_GLASS_DARK("Glass Dark"),
    LIQUID_GLASS_LIGHT("Glass Light"),
    SOLID_CUSTOM("Solid Color"),
    GRADIENT_GLASS("Aurora Glass")
}

@Serializable
data class IconAppearanceConfig(
    val shape: IconShape = IconShape.FLOWER,
    val backgroundMode: IconBackgroundMode = IconBackgroundMode.ADAPTIVE_ORIGINAL,
    val customBackgroundColor: Long = 0xFF1C2338L,
    val foregroundScale: Float = 1.0f,
    val glassBorderEnabled: Boolean = true
) {
    val cacheKey: String
        get() = "${shape.name}_${backgroundMode.name}_${customBackgroundColor}_${(foregroundScale * 100).toInt()}_$glassBorderEnabled"
}

@Serializable
enum class GestureAction(val label: String) {
    EXPAND_NOTIFICATIONS("Notifications"),
    OPEN_SEARCH("Quick Search"),
    OPEN_DRAWER("App Drawer"),
    OPEN_SETTINGS("Launcher Settings"),
    OPEN_APP("Open App"),
    NONE("None")
}

@Serializable
data class DockPage(
    val slots: List<String?> = List(DOCK_COLUMNS) { null }
) {
    companion object {
        const val DOCK_COLUMNS = 5

        /** Slot values with this prefix reference a [HomeFolderItem] (with inDock = true) by id. */
        const val FOLDER_SLOT_PREFIX = "folder:"

        fun folderSlot(folderId: String): String = "$FOLDER_SLOT_PREFIX$folderId"

        fun folderIdOf(slot: String?): String? =
            slot?.takeIf { it.startsWith(FOLDER_SLOT_PREFIX) }?.removePrefix(FOLDER_SLOT_PREFIX)
    }
}

@Serializable
data class DrawerFolder(
    val id: String,
    val name: String,
    val categoryId: String,
    val packageNames: List<String> = emptyList(),
    val customColor: Long? = null
) {
    val orderKey: String
        get() = "$FOLDER_KEY_PREFIX$id"

    fun withMovedPackage(fromPackage: String, toPackage: String): DrawerFolder {
        if (fromPackage == toPackage) return this
        val mutable = packageNames.toMutableList()
        val fromIndex = mutable.indexOf(fromPackage)
        val toIndex = mutable.indexOf(toPackage)
        if (fromIndex < 0 || toIndex < 0) return this
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return copy(packageNames = mutable)
    }

    fun withSortedPackages(
        labelOf: (String) -> String?,
        descending: Boolean = false
    ): DrawerFolder {
        val comparator = compareBy<String> { labelOf(it) == null }
            .thenBy { pkg -> (labelOf(pkg) ?: pkg).lowercase() }
        val sorted = if (descending) {
            val resolved = packageNames.filter { labelOf(it) != null }
                .sortedByDescending { (labelOf(it) ?: it).lowercase() }
            val unresolved = packageNames.filter { labelOf(it) == null }
            resolved + unresolved
        } else {
            packageNames.sortedWith(comparator)
        }
        return copy(packageNames = sorted)
    }

    companion object {
        const val FOLDER_KEY_PREFIX = "folder:"
    }
}

sealed interface DrawerGridEntry {
    val orderKey: String

    data class AppEntry(val app: AppInfo) : DrawerGridEntry {
        override val orderKey: String get() = app.componentKey
    }

    data class FolderEntry(
        val folder: DrawerFolder,
        val apps: List<AppInfo>
    ) : DrawerGridEntry {
        override val orderKey: String get() = folder.orderKey
    }
}

@Serializable
data class HomeShortcutItem(
    val id: String,
    val packageName: String,
    val label: String,
    val shortcutId: String? = null,
    val col: Int = 2,
    val row: Int = 26
) {
    companion object {
        const val COL_SPAN = 4
        const val ROW_SPAN = 5
    }

    fun clamped(): HomeShortcutItem = copy(
        col = col.coerceIn(0, HomeWidgetItem.GRID_COLUMNS - COL_SPAN),
        row = row.coerceIn(0, HomeWidgetItem.GRID_ROWS - ROW_SPAN)
    )
}

@Serializable
data class HomeFolderItem(
    val id: String,
    val name: String,
    val packageNames: List<String> = emptyList(),
    val col: Int = 2,
    val row: Int = 20,
    val customColor: Long? = null,
    /** True when the folder lives in a dock slot instead of on the home canvas. */
    val inDock: Boolean = false
) {
    fun clamped(): HomeFolderItem = copy(
        col = col.coerceIn(0, HomeWidgetItem.GRID_COLUMNS - HomeShortcutItem.COL_SPAN),
        row = row.coerceIn(0, HomeWidgetItem.GRID_ROWS - HomeShortcutItem.ROW_SPAN)
    )

    fun withMovedPackage(fromPackage: String, toPackage: String): HomeFolderItem {
        if (fromPackage == toPackage) return this
        val mutable = packageNames.toMutableList()
        val fromIndex = mutable.indexOf(fromPackage)
        val toIndex = mutable.indexOf(toPackage)
        if (fromIndex < 0 || toIndex < 0) return this
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return copy(packageNames = mutable)
    }

    fun withSortedPackages(
        labelOf: (String) -> String?,
        descending: Boolean = false
    ): HomeFolderItem {
        val sorted = if (descending) {
            val resolved = packageNames.filter { labelOf(it) != null }
                .sortedByDescending { (labelOf(it) ?: it).lowercase() }
            val unresolved = packageNames.filter { labelOf(it) == null }
            resolved + unresolved
        } else {
            packageNames.sortedWith(
                compareBy<String> { labelOf(it) == null }
                    .thenBy { pkg -> (labelOf(pkg) ?: pkg).lowercase() }
            )
        }
        return copy(packageNames = sorted)
    }
}

@Serializable
data class HomeWidgetItem(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val col: Int = 2,
    val row: Int = 2,
    val colSpan: Int = 20,
    val rowSpan: Int = 8,
    val zIndex: Int = 0,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val snapToGrid: Boolean = true
) {
    companion object {
        const val GRID_COLUMNS = 24
        const val GRID_ROWS = 36
        const val MIN_COL_SPAN = 4
        const val MIN_ROW_SPAN = 3
        const val MAX_FINE_OFFSET_DP = 32f
        const val MIN_Z_INDEX = -10
        const val MAX_Z_INDEX = 20
    }

    fun clamped(): HomeWidgetItem {
        val safeColSpan = colSpan.coerceIn(MIN_COL_SPAN, GRID_COLUMNS)
        val safeRowSpan = rowSpan.coerceIn(MIN_ROW_SPAN, GRID_ROWS)
        val safeCol = col.coerceIn(0, GRID_COLUMNS - safeColSpan)
        val safeRow = row.coerceIn(0, GRID_ROWS - safeRowSpan)
        return copy(
            col = safeCol,
            row = safeRow,
            colSpan = safeColSpan,
            rowSpan = safeRowSpan,
            zIndex = zIndex.coerceIn(MIN_Z_INDEX, MAX_Z_INDEX),
            offsetXDp = offsetXDp.coerceIn(-MAX_FINE_OFFSET_DP, MAX_FINE_OFFSET_DP),
            offsetYDp = offsetYDp.coerceIn(-MAX_FINE_OFFSET_DP, MAX_FINE_OFFSET_DP)
        )
    }
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class ColorSource(val label: String) {
    DEFAULT("Default"),
    WALLPAPER("Wallpaper"),
    CUSTOM("Custom")
}

@Serializable
enum class SurfaceStyle(val label: String) {
    FLAT("Flat"),
    GLASS("Glass"),
    MATERIAL_EXPRESSIVE("Expressive")
}

@Serializable
enum class VibrationStrength(val label: String) {
    OFF("Off"),
    LIGHT("Light"),
    DEFAULT("Default"),
    STRONG("Strong"),
    CUSTOM("Custom")
}

@Serializable
enum class StatusBarVisibility(val label: String) {
    AUTO("Auto"),
    VISIBLE("Visible"),
    HIDDEN("Hidden")
}

@Serializable
enum class StatusBarIconStyle(val label: String) {
    AUTO("Auto"),
    DARK("Dark"),
    LIGHT("Light")
}

@Serializable
enum class RefreshRateMode(val label: String, val targetHz: Float?) {
    MAX("Max", null),
    HZ_90("90 Hz", 90f),
    HZ_60("60 Hz", 60f),
    SYSTEM("System", 0f)
}

@Serializable
enum class GestureGuideStyle(val label: String) {
    FLOATING("Floating"),
    EDGE("Static"),
    OFF("Off")
}

@Serializable
enum class FolderDialogStyle(val label: String) {
    IMMERSIVE("Immersive"),
    CENTERED("Centered")
}

@Serializable
enum class FolderPreviewStyle(val label: String) {
    CONTAINED("Contained"),
    CLIPPED("Clipped"),
    UNCLIPPED("Unclipped")
}

@Serializable
enum class FolderBackgroundMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class DrawerTransitionStyle(val label: String) {
    FADE("Fade"),
    ZOOM("Zoom"),
    BLUR("Blur"),
    NONE("None")
}

@Serializable
enum class CategoryBarPosition(val label: String) {
    BOTTOM("Bottom"),
    LEFT("Left"),
    RIGHT("Right")
}

@Serializable
data class CustomThemeColors(
    val enabled: Boolean = false,
    val accentArgb: Long? = null,
    val panelArgb: Long? = null,
    val strokeArgb: Long? = null,
    val textArgb: Long? = null
)

@Serializable
enum class SettingsRoute {
    HOME,
    APPEARANCE,
    ICONS,
    GESTURES,
    BACKUP,
    HOME_SCREEN,
    DRAWER,
    SECURITY,
    TROUBLESHOOTING,
    VERSION_INFO
}

@Serializable
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val colorSource: ColorSource = ColorSource.WALLPAPER,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.GLASS,
    val seedArgb: Long = 0xFF5B6CE1L,
    val customThemeColors: CustomThemeColors = CustomThemeColors(),
    val vibrationStrength: VibrationStrength = VibrationStrength.DEFAULT,
    val customVibrationMs: Int = 45,
    val customVibrationAmplitude: Int = 255,
    val drawerColumns: Int = 5,
    val drawerIconSizeDp: Int = 50,
    val drawerLabelSizeSp: Int = 12,
    val drawerTwoLineLabels: Boolean = false,
    val stackFromBottom: Boolean = true,
    val bottomRightIconFlow: Boolean = false,
    val showDrawerLabels: Boolean = true,
    val closeDrawerOnLaunch: Boolean = true,
    val showPlayStoreIcon: Boolean = true,
    val highlightNewApps: Boolean = true,
    val folderDialogStyle: FolderDialogStyle = FolderDialogStyle.IMMERSIVE,
    val folderPreviewStyle: FolderPreviewStyle = FolderPreviewStyle.CONTAINED,
    val folderBackgroundMode: FolderBackgroundMode = FolderBackgroundMode.AUTO,
    val dockColumns: Int = 5,
    val dockIconSizeDp: Int = 48,
    val showDockLabels: Boolean = false,
    val showDockBackground: Boolean = true,
    val showDockPageIndicator: Boolean = true,
    val wrapDockSwipe: Boolean = false,
    val dockCornerRadiusDp: Float = 28f,
    val dockUseCustomColor: Boolean = false,
    val dockBackgroundColor: Long = 0xFF121622L,
    val statusBarVisibility: StatusBarVisibility = StatusBarVisibility.AUTO,
    val statusBarIconStyle: StatusBarIconStyle = StatusBarIconStyle.AUTO,
    val lockPortrait: Boolean = false,
    val refreshRateMode: RefreshRateMode = RefreshRateMode.MAX,
    val capRefreshRateOnLowBattery: Boolean = true,
    val lowerRefreshRateWhenIdle: Boolean = true,
    val drawerTransitionStyle: DrawerTransitionStyle = DrawerTransitionStyle.FADE,
    val showNotificationBadges: Boolean = true,
    val showNotificationCount: Boolean = false,
    val rememberLastCategory: Boolean = true,
    val lastCategoryId: String = AppCategory.COMMUNICATION.id,
    val showCategoryBar: Boolean = true,
    val categoryBarPosition: CategoryBarPosition = CategoryBarPosition.BOTTOM,
    val showCategoryLabels: Boolean = true,
    val wrapCategorySwipe: Boolean = false,
    val hiddenCategoryIds: Set<String> = emptySet(),
    val customCategories: List<DrawerCategory> = emptyList(),
    val categoryRenames: Map<String, String> = emptyMap(),
    val categoryIconOverrides: Map<String, String> = emptyMap(),
    val dockGlassOpacity: Float = 0.68f,
    val swipeUpAction: GestureAction = GestureAction.OPEN_DRAWER,
    val swipeUpAppPackage: String? = null,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val swipeDownAppPackage: String? = null,
    val swipeLeftAction: GestureAction = GestureAction.NONE,
    val swipeLeftAppPackage: String? = null,
    val swipeRightAction: GestureAction = GestureAction.NONE,
    val swipeRightAppPackage: String? = null,
    val doubleTapAction: GestureAction = GestureAction.OPEN_SEARCH,
    val doubleTapAppPackage: String? = null,
    val gestureGuideStyle: GestureGuideStyle = GestureGuideStyle.FLOATING,
    val iconAppearance: IconAppearanceConfig = IconAppearanceConfig(),
    val biometricEnabled: Boolean = true,
    val requireKeyAndBiometric: Boolean = false,
    val diagnosticLoggingEnabled: Boolean = true
) {
    val vibrationMs: Int
        get() = when (vibrationStrength) {
            VibrationStrength.OFF -> 0
            VibrationStrength.LIGHT -> 18
            VibrationStrength.DEFAULT -> 35
            VibrationStrength.STRONG -> 65
            VibrationStrength.CUSTOM -> customVibrationMs.coerceIn(1, 250)
        }

    val vibrationAmplitude: Int
        get() = when (vibrationStrength) {
            VibrationStrength.OFF -> 0
            VibrationStrength.LIGHT -> 140
            VibrationStrength.DEFAULT -> 210
            VibrationStrength.STRONG -> 255
            VibrationStrength.CUSTOM -> customVibrationAmplitude.coerceIn(40, 255)
        }

    fun isDark(systemDark: Boolean): Boolean = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val visibleCategories: List<AppCategory>
        get() = AppCategory.entries
            .filterNot { it.id in hiddenCategoryIds }
            .ifEmpty { listOf(AppCategory.COMMUNICATION) }

    val allDrawerCategories: List<DrawerCategory>
        get() {
            val builtIn = AppCategory.entries.map { cat ->
                val renamed = categoryRenames[cat.id]?.trim()?.takeIf { it.isNotEmpty() }
                DrawerCategory(
                    id = cat.id,
                    label = renamed ?: cat.label,
                    shortLabel = (renamed ?: cat.shortLabel).take(8),
                    iconKey = categoryIconOverrides[cat.id] ?: cat.defaultIconKey,
                    isCustom = false
                )
            }
            val custom = customCategories.map { cat ->
                val renamed = categoryRenames[cat.id]?.trim()?.takeIf { it.isNotEmpty() }
                cat.copy(
                    label = renamed ?: cat.label,
                    shortLabel = (renamed ?: cat.shortLabel).take(8),
                    iconKey = categoryIconOverrides[cat.id] ?: cat.iconKey,
                    isCustom = true
                )
            }
            return builtIn + custom
        }

    val visibleDrawerCategories: List<DrawerCategory>
        get() = allDrawerCategories
            .filterNot { it.id in hiddenCategoryIds }
            .ifEmpty { listOf(allDrawerCategories.first()) }
}

enum class LauncherOverlay {
    NONE,
    DRAWER,
    HIDDEN_VAULT,
    SETTINGS
}
