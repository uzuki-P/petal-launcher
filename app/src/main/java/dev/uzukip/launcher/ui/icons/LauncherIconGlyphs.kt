package dev.uzukip.launcher.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

data class IconGlyphOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object LauncherIconGlyphs {
    val all: List<IconGlyphOption> = listOf(
        IconGlyphOption("call", "Comms", Icons.Rounded.Call),
        IconGlyphOption("public", "Internet", Icons.Rounded.Public),
        IconGlyphOption("games", "Games", Icons.Rounded.SportsEsports),
        IconGlyphOption("media", "Media", Icons.Rounded.PlayCircle),
        IconGlyphOption("build", "Tools", Icons.Rounded.Build),
        IconGlyphOption("settings", "System", Icons.Rounded.Settings),
        IconGlyphOption("chat", "Chat", Icons.Rounded.Chat),
        IconGlyphOption("camera", "Camera", Icons.Rounded.CameraAlt),
        IconGlyphOption("music", "Music", Icons.Rounded.MusicNote),
        IconGlyphOption("work", "Work", Icons.Rounded.Work),
        IconGlyphOption("shopping", "Shopping", Icons.Rounded.ShoppingBag),
        IconGlyphOption("finance", "Finance", Icons.Rounded.AccountBalance),
        IconGlyphOption("book", "Reading", Icons.Rounded.MenuBook),
        IconGlyphOption("school", "Study", Icons.Rounded.School),
        IconGlyphOption("fitness", "Health", Icons.Rounded.FitnessCenter),
        IconGlyphOption("map", "Travel", Icons.Rounded.Map),
        IconGlyphOption("car", "Auto", Icons.Rounded.DirectionsCar),
        IconGlyphOption("code", "Dev", Icons.Rounded.Code),
        IconGlyphOption("terminal", "Shell", Icons.Rounded.Terminal),
        IconGlyphOption("cafe", "Food", Icons.Rounded.LocalCafe),
        IconGlyphOption("palette", "Design", Icons.Rounded.Palette),
        IconGlyphOption("star", "Favorites", Icons.Rounded.Star),
        IconGlyphOption("heart", "Personal", Icons.Rounded.Favorite),
        IconGlyphOption("bookmark", "Saved", Icons.Rounded.Bookmark),
        IconGlyphOption("sparkle", "AI", Icons.Rounded.AutoAwesome),
        IconGlyphOption("folder", "Folder", Icons.Rounded.Folder),
        IconGlyphOption("home", "Home", Icons.Rounded.Home),
        IconGlyphOption("apps", "Apps", Icons.Rounded.Apps),
        IconGlyphOption("bell", "Alerts", Icons.Rounded.Notifications)
    )

    private val byKey: Map<String, ImageVector> = all.associate { it.key to it.icon }

    fun resolve(key: String?): ImageVector = byKey[key] ?: Icons.Rounded.Apps
}
