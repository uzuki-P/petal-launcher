package dev.uzukip.launcher.platform

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import android.view.View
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
import dev.uzukip.launcher.model.RefreshRateMode
import dev.uzukip.launcher.model.StatusBarVisibility
import kotlin.math.abs

fun supportsWallpaperColors(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private const val LOW_BATTERY_THRESHOLD_PCT = 20

fun isLowBatteryOrPowerSave(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    if (powerManager?.isPowerSaveMode == true) return true
    val batteryIntent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull() ?: return false
    val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    if (isCharging) return false
    val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return false
    return (level * 100) / scale <= LOW_BATTERY_THRESHOLD_PCT
}

/**
 * Applies the user's preferred launcher refresh rate (Max 120+ Hz, 90 Hz, 60 Hz, or System),
 * optionally capping to 60 Hz on low battery and dropping to the lowest refresh rate when idle.
 */
@Suppress("DEPRECATION")
fun applyRefreshRate(
    activity: Activity,
    mode: RefreshRateMode,
    capOnLowBattery: Boolean,
    targetView: View? = null,
    idleLowRefresh: Boolean = false
) {
    runCatching {
        val window = activity.window ?: return
        val isHighMode = mode == RefreshRateMode.MAX || mode == RefreshRateMode.HZ_90
        val effectiveMode = if (
            capOnLowBattery &&
            isHighMode &&
            isLowBatteryOrPowerSave(activity)
        ) {
            RefreshRateMode.HZ_60
        } else {
            mode
        }
        val dropForIdle = idleLowRefresh &&
            (effectiveMode == RefreshRateMode.MAX || effectiveMode == RefreshRateMode.HZ_90)

        val attrs = window.attributes
        val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            activity.windowManager?.defaultDisplay
        }

        var desiredModeId = 0
        var desiredHz = 0f
        if (effectiveMode != RefreshRateMode.SYSTEM && display != null) {
            val currentMode = display.mode
            val sameResModes = display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { listOf(currentMode) }

            val pickedMode = when {
                dropForIdle -> sameResModes.minByOrNull { it.refreshRate } ?: currentMode
                effectiveMode == RefreshRateMode.MAX ->
                    sameResModes.maxByOrNull { it.refreshRate } ?: currentMode
                effectiveMode == RefreshRateMode.HZ_90 || effectiveMode == RefreshRateMode.HZ_60 -> {
                    val target = effectiveMode.targetHz ?: 60f
                    sameResModes
                        .filter { it.refreshRate <= target + 1f }
                        .maxByOrNull { it.refreshRate }
                        ?: sameResModes.minByOrNull { abs(it.refreshRate - target) }
                        ?: currentMode
                }
                else -> currentMode
            }
            desiredModeId = pickedMode.modeId
            desiredHz = if (dropForIdle) {
                pickedMode.refreshRate
            } else {
                effectiveMode.targetHz ?: pickedMode.refreshRate
            }
        }

        if (attrs.preferredDisplayModeId != desiredModeId || attrs.preferredRefreshRate != desiredHz) {
            attrs.preferredDisplayModeId = desiredModeId
            attrs.preferredRefreshRate = desiredHz
            window.attributes = attrs
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Keep touch boost enabled during idle drop so hardware touch ramps back immediately.
            window.setFrameRateBoostOnTouchEnabled(effectiveMode != RefreshRateMode.HZ_60)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val powerBalanced = dropForIdle ||
                effectiveMode == RefreshRateMode.SYSTEM ||
                effectiveMode == RefreshRateMode.HZ_60
            window.isFrameRatePowerSavingsBalanced = powerBalanced
            val viewRate = when {
                dropForIdle -> View.REQUESTED_FRAME_RATE_CATEGORY_LOW
                effectiveMode == RefreshRateMode.MAX -> View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
                effectiveMode == RefreshRateMode.HZ_90 -> 90f
                effectiveMode == RefreshRateMode.HZ_60 -> 60f
                else -> View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
            }
            window.decorView.requestedFrameRate = viewRate
            targetView?.requestedFrameRate = viewRate
        }
    }.onFailure { err ->
        CrashLogStore.log("Display", "applyRefreshRate failed", err)
    }
}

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
    lockPortrait: Boolean = false,
    refreshRateMode: RefreshRateMode = RefreshRateMode.MAX,
    capRefreshRateOnLowBattery: Boolean = true,
    lowerRefreshRateWhenIdle: Boolean = true,
    onRefreshRateConfigApplied: (() -> Unit)? = null
) {
    val view = LocalView.current
    LaunchedEffect(
        view,
        darkStatusIcons,
        darkNavIcons,
        statusBarVisibility,
        lockPortrait,
        refreshRateMode,
        capRefreshRateOnLowBattery,
        lowerRefreshRateWhenIdle
    ) {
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
        applyRefreshRate(activity, refreshRateMode, capRefreshRateOnLowBattery, view, idleLowRefresh = false)
        onRefreshRateConfigApplied?.invoke()
    }
}
