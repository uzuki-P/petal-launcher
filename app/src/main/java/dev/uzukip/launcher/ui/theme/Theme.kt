package dev.uzukip.launcher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import dev.uzukip.launcher.model.ColorSource
import dev.uzukip.launcher.model.CustomThemeColors
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.model.SurfaceStyle

val LocalCustomThemeColors = staticCompositionLocalOf { CustomThemeColors() }

object GlassColors {
    val SurfaceDark = Color(0xFF121622)
    val SurfaceElevated = Color(0xFF1A2033)
    val AccentBlue = Color(0xFF8AB4F8)
    val AccentSoft = Color(0xFFBFD7FF)
    val TextPrimary = Color(0xFFF5F7FC)
    val TextSecondary = Color(0xFFB7C0D6)
    val Danger = Color(0xFFFF7B7B)
    val Success = Color(0xFF7BE0A3)

    val PresetIconSwatches: List<Long> = listOf(
        0xFF1C2338L,
        0xFF283556L,
        0xFF1E2D2FL,
        0xFF332640L,
        0xFF3D2929L,
        0xFFF2F4F8L,
        0xFFDCE6F7L,
        0xFF111318L
    )

    val PresetThemeSeeds: List<Long> = listOf(
        0xFF5B6CE1L,
        0xFF2E7D6FL,
        0xFF8B5CF6L,
        0xFFD96B43L,
        0xFF3B82F6L,
        0xFFB4536CL
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PetalLauncherTheme(
    settings: LauncherSettings = LauncherSettings(),
    wallpaperScheme: ColorScheme? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = settings.isDark(systemDark)
    val useAmoled = dark && settings.amoledBlack
    val seed = if (settings.colorSource == ColorSource.CUSTOM) settings.seedArgb else 0xFF5B6CE1L
    val generatedScheme = remember(seed, dark, useAmoled) {
        dynamicColorScheme(
            seedColor = Color(seed.toInt()),
            isDark = dark,
            isAmoled = useAmoled,
            style = PaletteStyle.TonalSpot,
            contrastLevel = 0.0
        )
    }
    val baseScheme = if (settings.colorSource == ColorSource.WALLPAPER) {
        wallpaperScheme ?: generatedScheme
    } else {
        generatedScheme
    }
    val amoledScheme = if (useAmoled) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0A),
            surfaceContainer = Color(0xFF101010)
        )
    } else {
        baseScheme
    }
    val custom = settings.customThemeColors
    val scheme = if (custom.enabled) {
        val accent = custom.accentArgb?.let { Color(it.toInt()) }
        val panel = custom.panelArgb?.let { Color(it.toInt()) }
        val stroke = custom.strokeArgb?.let { Color(it.toInt()) }
        val text = custom.textArgb?.let { Color(it.toInt()) }
        amoledScheme.copy(
            primary = accent ?: amoledScheme.primary,
            surfaceContainerLow = panel ?: amoledScheme.surfaceContainerLow,
            surfaceContainer = panel ?: amoledScheme.surfaceContainer,
            surfaceContainerHigh = panel ?: amoledScheme.surfaceContainerHigh,
            outline = stroke ?: amoledScheme.outline,
            outlineVariant = stroke?.copy(alpha = 0.65f) ?: amoledScheme.outlineVariant,
            onSurface = text ?: amoledScheme.onSurface,
            onBackground = text ?: amoledScheme.onBackground
        )
    } else {
        amoledScheme
    }
    // Keep one MaterialExpressiveTheme root so settings changes preserve state without flashes.
    CompositionLocalProvider(LocalCustomThemeColors provides custom) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            content = content
        )
    }
}

@Composable
fun Modifier.launcherSurface(
    style: SurfaceStyle,
    shape: Shape = RoundedCornerShape(28.dp),
    glassAlpha: Float = 0.68f,
    tint: Color = GlassColors.SurfaceDark,
    useCustomTint: Boolean = false
): Modifier {
    val custom = LocalCustomThemeColors.current
    val effectiveTint = when {
        useCustomTint -> tint
        custom.enabled && custom.panelArgb != null -> Color(custom.panelArgb.toInt())
        else -> tint
    }
    val effectiveUseTint = useCustomTint || (custom.enabled && custom.panelArgb != null)
    val customStroke = if (custom.enabled && custom.strokeArgb != null) Color(custom.strokeArgb.toInt()) else null
    return when (style) {
        SurfaceStyle.GLASS -> liquidGlassSurface(
            shape = shape,
            alpha = glassAlpha,
            tint = effectiveTint,
            strokeColor = customStroke
        )
        SurfaceStyle.FLAT -> this
            .clip(shape)
            .background(
                (if (effectiveUseTint) effectiveTint else Color(0xFF151821)).copy(alpha = glassAlpha.coerceIn(0.15f, 0.98f)),
                shape
            )
            .border(1.dp, customStroke?.copy(alpha = 0.65f) ?: Color.White.copy(alpha = 0.08f), shape)
        SurfaceStyle.MATERIAL_EXPRESSIVE -> this
            .clip(shape)
            .background(
                (if (effectiveUseTint) effectiveTint else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .copy(alpha = if (effectiveUseTint) glassAlpha.coerceIn(0.15f, 0.98f) else 1f),
                shape
            )
            .border(1.dp, customStroke?.copy(alpha = 0.7f) ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shape)
    }
}

fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(28.dp),
    alpha: Float = 0.68f,
    borderWidth: Dp = 1.dp,
    tint: Color = GlassColors.SurfaceDark,
    strokeColor: Color? = null
): Modifier = this
    .clip(shape)
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                tint.copy(alpha = (alpha + 0.08f).coerceIn(0f, 0.96f)),
                tint.copy(alpha = alpha.coerceIn(0f, 0.94f))
            )
        ),
        shape = shape
    )
    .border(
        width = borderWidth,
        brush = Brush.verticalGradient(
            colors = if (strokeColor != null) {
                listOf(strokeColor.copy(alpha = 0.85f), strokeColor.copy(alpha = 0.35f), strokeColor.copy(alpha = 0.65f))
            } else {
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.16f)
                )
            }
        ),
        shape = shape
    )
