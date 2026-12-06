package dev.uzukip.launcher.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppCategory(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    COMMUNICATION("phone", "Communication", "Comms"),
    INTERNET("internet", "Internet", "Web"),
    GAMES("games", "Games", "Games"),
    MEDIA("media", "Media", "Media"),
    UTILITIES("utility", "Utilities", "Tools"),
    SETTINGS("settings", "Settings", "System");

    companion object {
        fun fromId(id: String?): AppCategory? = entries.firstOrNull { it.id == id }
    }
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val isSystemApp: Boolean = false
) {
    val componentKey: String
        get() = "$packageName/$activityName"
}

@Serializable
enum class IconShape(val label: String) {
    FLOWER("Flower"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    TEARDROP("Teardrop"),
    HEXAGON("Hexagon")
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
    NONE("None")
}

@Serializable
data class DockPage(
    val slots: List<String?> = List(DOCK_COLUMNS) { null }
) {
    companion object {
        const val DOCK_COLUMNS = 5
    }
}

@Serializable
data class DrawerFolder(
    val id: String,
    val name: String,
    val categoryId: String,
    val packageNames: List<String> = emptyList()
) {
    val orderKey: String
        get() = "$FOLDER_KEY_PREFIX$id"

    companion object {
        const val FOLDER_KEY_PREFIX = "folder:"
    }
}

sealed interface DrawerGridEntry {
    val orderKey: String

    data class AppEntry(val app: AppInfo) : DrawerGridEntry {
        override val orderKey: String get() = app.packageName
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
data class HomeWidgetItem(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val col: Int = 2,
    val row: Int = 2,
    val colSpan: Int = 20,
    val rowSpan: Int = 8
) {
    companion object {
        const val GRID_COLUMNS = 24
        const val GRID_ROWS = 36
        const val MIN_COL_SPAN = 4
        const val MIN_ROW_SPAN = 3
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
            rowSpan = safeRowSpan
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
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorSource: ColorSource = ColorSource.WALLPAPER,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.GLASS,
    val seedArgb: Long = 0xFF5B6CE1L,
    val vibrationStrength: VibrationStrength = VibrationStrength.DEFAULT,
    val customVibrationMs: Int = 25,
    val drawerColumns: Int = 5,
    val stackFromBottom: Boolean = true,
    val bottomRightIconFlow: Boolean = false,
    val showDrawerLabels: Boolean = true,
    val showDockLabels: Boolean = false,
    val showDockBackground: Boolean = true,
    val showDockPageIndicator: Boolean = true,
    val dockCornerRadiusDp: Float = 28f,
    val dockUseCustomColor: Boolean = false,
    val dockBackgroundColor: Long = 0xFF121622L,
    val rememberLastCategory: Boolean = true,
    val lastCategoryId: String = AppCategory.COMMUNICATION.id,
    val dockGlassOpacity: Float = 0.68f,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.OPEN_SEARCH,
    val iconAppearance: IconAppearanceConfig = IconAppearanceConfig(),
    val biometricEnabled: Boolean = true,
    val requireKeyAndBiometric: Boolean = false
) {
    val vibrationMs: Int
        get() = when (vibrationStrength) {
            VibrationStrength.OFF -> 0
            VibrationStrength.LIGHT -> 12
            VibrationStrength.DEFAULT -> 25
            VibrationStrength.STRONG -> 50
            VibrationStrength.CUSTOM -> customVibrationMs.coerceIn(1, 200)
        }

    fun isDark(systemDark: Boolean): Boolean = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

enum class LauncherOverlay {
    NONE,
    DRAWER,
    HIDDEN_VAULT,
    SETTINGS
}
