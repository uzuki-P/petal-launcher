package dev.uzukip.launcher.platform

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.StatusBarVisibility

fun supportsWallpaperColors(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun wallpaperColorScheme(dark: Boolean): ColorScheme? {
    val context = LocalContext.current
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }.onFailure { err ->
            CrashLogStore.log("Theme", "dynamicColorScheme failed, falling back", err)
        }.getOrNull()
    } else {
        null
    }
}

@Composable
fun MatchSystemBarsToTheme(
    activity: Activity,
    darkStatusIcons: Boolean,
    darkNavIcons: Boolean = darkStatusIcons,
    statusBarVisibility: StatusBarVisibility = StatusBarVisibility.AUTO,
    lockPortrait: Boolean = false
) {
    val view = LocalView.current
    LaunchedEffect(view, darkStatusIcons, darkNavIcons, statusBarVisibility, lockPortrait) {
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = darkStatusIcons
        controller.isAppearanceLightNavigationBars = darkNavIcons
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        when (statusBarVisibility) {
            StatusBarVisibility.HIDDEN -> controller.hide(WindowInsetsCompat.Type.statusBars())
            StatusBarVisibility.AUTO, StatusBarVisibility.VISIBLE ->
                controller.show(WindowInsetsCompat.Type.statusBars())
        }
        val desiredOrientation = if (lockPortrait) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (activity.requestedOrientation != desiredOrientation) {
            activity.requestedOrientation = desiredOrientation
        }
    }
}
