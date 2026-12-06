package dev.uzukip.launcher.platform

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dev.uzukip.launcher.model.LauncherSettings

class AndroidHaptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val isSupported: Boolean
        get() = vibrator?.hasVibrator() == true

    val hasAmplitudeControl: Boolean
        get() = vibrator?.hasAmplitudeControl() == true

    fun feedback(settings: LauncherSettings) = preview(settings.vibrationMs, settings.vibrationAmplitude)

    fun preview(durationMs: Int, amplitude: Int = 255) {
        val device = vibrator ?: return
        if (!device.hasVibrator() || durationMs <= 0) return
        val resolvedAmplitude = if (device.hasAmplitudeControl()) {
            amplitude.coerceIn(1, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        runCatching {
            device.vibrate(
                VibrationEffect.createOneShot(
                    durationMs.coerceIn(1, 250).toLong(),
                    resolvedAmplitude
                )
            )
        }
    }
}
