package dev.uzukip.launcher.ui.settings

import dev.uzukip.launcher.model.SettingsRoute

internal data class SettingsSearchEntry(
    val title: String,
    val sectionTitle: String,
    val route: SettingsRoute,
    val keywords: List<String> = emptyList(),
    val isWallpaperAction: Boolean = false
)

internal object SettingsSearch {
    val entries: List<SettingsSearchEntry> = listOf(
        // Wallpaper
        SettingsSearchEntry(
            title = "Wallpaper",
            sectionTitle = "Home & Appearance",
            route = SettingsRoute.HOME,
            keywords = listOf("background", "image", "photo", "wallpaper picker"),
            isWallpaperAction = true
        ),

        // Global appearance
        SettingsSearchEntry(
            title = "Global appearance",
            sectionTitle = "Appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("theme", "aesthetic", "style", "colors", "dark", "light")
        ),
        SettingsSearchEntry(
            title = "Theme Mode & AMOLED Black",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("dark mode", "light mode", "system", "amoled", "oled", "black")
        ),
        SettingsSearchEntry(
            title = "Launcher Aesthetic",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("glass", "flat", "material expressive", "surface style")
        ),
        SettingsSearchEntry(
            title = "Home Transition Animation",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("drawer transition", "fade", "zoom", "blur", "animation")
        ),
        SettingsSearchEntry(
            title = "Custom Theme Color Editor",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("custom colors", "accent", "primary", "palette", "override")
        ),
        SettingsSearchEntry(
            title = "Color Source",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("wallpaper colors", "material you", "dynamic color", "petal")
        ),
        SettingsSearchEntry(
            title = "Vibration & Haptics",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("haptic", "feedback", "vibrate", "strength", "amplitude")
        ),
        SettingsSearchEntry(
            title = "Notification Badges",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("dots", "unread", "count", "notifications")
        ),
        SettingsSearchEntry(
            title = "Screen & Status Bar",
            sectionTitle = "Global appearance",
            route = SettingsRoute.APPEARANCE,
            keywords = listOf("status bar", "clock", "icons", "portrait", "orientation", "rotation", "lock")
        ),

        // Icons
        SettingsSearchEntry(
            title = "Icon appearance",
            sectionTitle = "Global appearance",
            route = SettingsRoute.ICONS,
            keywords = listOf(
                "icon shape", "flower", "squircle", "circle", "square", "teardrop",
                "leaf", "pebble", "vessel", "arch", "hexagon", "octagon",
                "clover", "cookie", "diamond", "shield",
                "adaptive", "foreground scale", "glass rim"
            )
        ),

        // Gestures
        SettingsSearchEntry(
            title = "Gestures",
            sectionTitle = "Controls",
            route = SettingsRoute.GESTURES,
            keywords = listOf("double tap", "swipe up", "swipe down", "swipe left", "swipe right", "notifications", "search")
        ),

        // Backup
        SettingsSearchEntry(
            title = "Backup & Restore",
            sectionTitle = "Data",
            route = SettingsRoute.BACKUP,
            keywords = listOf("export", "import", "slbk", "json", "smart launcher", "restore")
        ),

        // Home screen
        SettingsSearchEntry(
            title = "Home screen",
            sectionTitle = "Pages",
            route = SettingsRoute.HOME_SCREEN,
            keywords = listOf("dock", "columns", "icon size", "labels", "page indicator", "opacity", "corner radius")
        ),
        SettingsSearchEntry(
            title = "Dock layout & appearance",
            sectionTitle = "Home screen",
            route = SettingsRoute.HOME_SCREEN,
            keywords = listOf("dock background", "dock labels", "dock opacity", "dock color", "dock columns")
        ),

        // App page / Drawer
        SettingsSearchEntry(
            title = "App page",
            sectionTitle = "Pages",
            route = SettingsRoute.DRAWER,
            keywords = listOf("app drawer", "grid", "columns", "labels", "two-line")
        ),
        SettingsSearchEntry(
            title = "Drawer behavior",
            sectionTitle = "App page",
            route = SettingsRoute.DRAWER,
            keywords = listOf("stack from bottom", "bottom-right", "close on launch", "play store", "new apps", "remember last category")
        ),
        SettingsSearchEntry(
            title = "Folders",
            sectionTitle = "App page",
            route = SettingsRoute.DRAWER,
            keywords = listOf("folder preview", "folder dialog", "folder background", "contained", "clipped")
        ),
        SettingsSearchEntry(
            title = "Categories",
            sectionTitle = "App page",
            route = SettingsRoute.DRAWER,
            keywords = listOf("category bar", "left", "right", "bottom", "wrap", "custom category", "reset categories")
        ),

        // Security
        SettingsSearchEntry(
            title = "Security & Hidden Apps",
            sectionTitle = "Other",
            route = SettingsRoute.SECURITY,
            keywords = listOf("hidden", "vault", "pin", "password", "key", "fingerprint", "biometrics", "hide apps")
        ),

        // Troubleshooting
        SettingsSearchEntry(
            title = "Troubleshooting & Diagnostics",
            sectionTitle = "Other",
            route = SettingsRoute.TROUBLESHOOTING,
            keywords = listOf("default launcher", "crash report", "logs", "diagnostics", "share", "clear")
        ),
        SettingsSearchEntry(
            title = "Diagnostic logging",
            sectionTitle = "Troubleshooting",
            route = SettingsRoute.TROUBLESHOOTING,
            keywords = listOf("logs", "turn off logs", "disable logging", "rotating", "crash logs")
        ),
        SettingsSearchEntry(
            title = "Default Launcher",
            sectionTitle = "Troubleshooting",
            route = SettingsRoute.TROUBLESHOOTING,
            keywords = listOf("home app", "set default", "reset default")
        )
    )

    fun search(query: String): List<SettingsSearchEntry> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        return entries
            .mapNotNull { entry ->
                val titleLower = entry.title.lowercase()
                val sectionLower = entry.sectionTitle.lowercase()
                val keywordsLower = entry.keywords.map { it.lowercase() }

                val allTokensMatch = tokens.all { token ->
                    titleLower.contains(token) ||
                        sectionLower.contains(token) ||
                        keywordsLower.any { it.contains(token) }
                }
                if (!allTokensMatch) return@mapNotNull null

                val score = when {
                    titleLower == trimmed -> 0
                    titleLower.startsWith(trimmed) -> 1
                    tokens.all { titleLower.contains(it) } -> 2
                    keywordsLower.any { it.startsWith(trimmed) } -> 3
                    else -> 4
                }
                score to entry
            }
            .sortedWith(compareBy<Pair<Int, SettingsSearchEntry>> { it.first }.thenBy { it.second.title.lowercase() })
            .map { it.second }
    }
}
