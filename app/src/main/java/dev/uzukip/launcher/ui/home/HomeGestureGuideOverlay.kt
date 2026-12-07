package dev.uzukip.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import kotlin.math.abs
import kotlin.math.hypot

enum class GestureDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

data class GestureGuideState(
    val visible: Boolean = false,
    val activeDirection: GestureDirection? = null,
    val progress: Float = 0f
) {
    val isArmed: Boolean
        get() = visible && activeDirection != null && progress >= 1f
}

internal fun computeGestureGuideState(
    totalX: Float,
    totalY: Float,
    thresholdPx: Float,
    showSlopPx: Float
): GestureGuideState {
    val distance = hypot(totalX.toDouble(), totalY.toDouble()).toFloat()
    if (distance < showSlopPx || thresholdPx <= 0f) {
        return GestureGuideState(visible = false)
    }
    val direction: GestureDirection
    val axisDistance: Float
    if (abs(totalY) >= abs(totalX)) {
        if (totalY < 0f) {
            direction = GestureDirection.UP
            axisDistance = -totalY
        } else {
            direction = GestureDirection.DOWN
            axisDistance = totalY
        }
    } else {
        if (totalX < 0f) {
            direction = GestureDirection.LEFT
            axisDistance = -totalX
        } else {
            direction = GestureDirection.RIGHT
            axisDistance = totalX
        }
    }
    return GestureGuideState(
        visible = true,
        activeDirection = direction,
        progress = (axisDistance / thresholdPx).coerceIn(0f, 1f)
    )
}

@Composable
fun HomeGestureGuideOverlay(
    guideState: GestureGuideState,
    uiState: LauncherUiState,
    appRepository: AppRepository,
    hiddenPackages: Set<String>,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val hasAnyBoundGesture = settings.swipeUpAction != GestureAction.NONE ||
        settings.swipeDownAction != GestureAction.NONE ||
        settings.swipeLeftAction != GestureAction.NONE ||
        settings.swipeRightAction != GestureAction.NONE

    AnimatedVisibility(
        visible = guideState.visible && hasAnyBoundGesture,
        enter = fadeIn(tween(110)) + scaleIn(tween(130), initialScale = 0.96f),
        exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.96f),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
            if (settings.swipeUpAction != GestureAction.NONE) {
                GestureDirectionPill(
                    direction = GestureDirection.UP,
                    action = settings.swipeUpAction,
                    app = resolveGestureApp(uiState, settings.swipeUpAppPackage, hiddenPackages),
                    appRepository = appRepository,
                    settings = settings,
                    isActive = guideState.activeDirection == GestureDirection.UP,
                    isArmed = guideState.isArmed && guideState.activeDirection == GestureDirection.UP,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
            if (settings.swipeDownAction != GestureAction.NONE) {
                GestureDirectionPill(
                    direction = GestureDirection.DOWN,
                    action = settings.swipeDownAction,
                    app = resolveGestureApp(uiState, settings.swipeDownAppPackage, hiddenPackages),
                    appRepository = appRepository,
                    settings = settings,
                    isActive = guideState.activeDirection == GestureDirection.DOWN,
                    isArmed = guideState.isArmed && guideState.activeDirection == GestureDirection.DOWN,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 96.dp)
                )
            }
            if (settings.swipeLeftAction != GestureAction.NONE) {
                GestureDirectionPill(
                    direction = GestureDirection.LEFT,
                    action = settings.swipeLeftAction,
                    app = resolveGestureApp(uiState, settings.swipeLeftAppPackage, hiddenPackages),
                    appRepository = appRepository,
                    settings = settings,
                    isActive = guideState.activeDirection == GestureDirection.LEFT,
                    isArmed = guideState.isArmed && guideState.activeDirection == GestureDirection.LEFT,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
            if (settings.swipeRightAction != GestureAction.NONE) {
                GestureDirectionPill(
                    direction = GestureDirection.RIGHT,
                    action = settings.swipeRightAction,
                    app = resolveGestureApp(uiState, settings.swipeRightAppPackage, hiddenPackages),
                    appRepository = appRepository,
                    settings = settings,
                    isActive = guideState.activeDirection == GestureDirection.RIGHT,
                    isArmed = guideState.isArmed && guideState.activeDirection == GestureDirection.RIGHT,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }
    }
}

private fun resolveGestureApp(
    uiState: LauncherUiState,
    packageName: String?,
    hiddenPackages: Set<String>
): AppInfo? {
    val pkg = packageName?.takeUnless { it in hiddenPackages } ?: return null
    return uiState.resolveApp(pkg)
}

@Composable
private fun GestureDirectionPill(
    direction: GestureDirection,
    action: GestureAction,
    app: AppInfo?,
    appRepository: AppRepository,
    settings: LauncherSettings,
    isActive: Boolean,
    isArmed: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = when {
            isArmed -> 1.08f
            isActive -> 1.03f
            else -> 0.96f
        },
        animationSpec = tween(110),
        label = "gestureHintScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = when {
            isArmed -> 1f
            isActive -> 0.94f
            else -> 0.68f
        },
        animationSpec = tween(110),
        label = "gestureHintAlpha"
    )

    val pillShape = RoundedCornerShape(24.dp)
    val bgColor = when {
        isArmed -> scheme.primaryContainer.copy(alpha = 0.94f)
        isActive -> Color(0xE61B2336)
        else -> Color(0xCC121726)
    }
    val borderColor = when {
        isArmed -> scheme.primary
        isActive -> GlassColors.AccentSoft.copy(alpha = 0.7f)
        else -> Color.White.copy(alpha = 0.18f)
    }
    val fgColor = if (isArmed) scheme.onPrimaryContainer else GlassColors.TextPrimary
    val arrowColor = if (isArmed) scheme.primary else GlassColors.AccentSoft

    val arrowIcon = when (direction) {
        GestureDirection.UP -> Icons.Rounded.KeyboardArrowUp
        GestureDirection.DOWN -> Icons.Rounded.KeyboardArrowDown
        GestureDirection.LEFT -> Icons.Rounded.KeyboardArrowLeft
        GestureDirection.RIGHT -> Icons.Rounded.KeyboardArrowRight
    }
    val label = if (action == GestureAction.OPEN_APP) {
        app?.label ?: "Open App"
    } else {
        when (action) {
            GestureAction.EXPAND_NOTIFICATIONS -> "Notifications"
            GestureAction.OPEN_SEARCH -> "Search"
            GestureAction.OPEN_DRAWER -> "App Drawer"
            GestureAction.OPEN_SETTINGS -> "Settings"
            GestureAction.OPEN_APP -> "Open App"
            GestureAction.NONE -> ""
        }
    }

    val iconSlot: @Composable () -> Unit = {
        if (action == GestureAction.OPEN_APP && app != null) {
            AdaptiveAppIcon(
                app = app,
                appRepository = appRepository,
                appearance = settings.iconAppearance,
                size = 28.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(fgColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = gestureActionIcon(action),
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    val arrowSlot: @Composable () -> Unit = {
        Icon(
            imageVector = arrowIcon,
            contentDescription = null,
            tint = arrowColor,
            modifier = Modifier.size(18.dp)
        )
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(contentAlpha)
            .widthIn(max = 160.dp)
            .clip(pillShape)
            .background(bgColor)
            .border(if (isArmed) 1.5.dp else 1.dp, borderColor, pillShape)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (direction == GestureDirection.LEFT || direction == GestureDirection.UP) {
            arrowSlot()
            iconSlot()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            iconSlot()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            arrowSlot()
        }
    }
}

private fun gestureActionIcon(action: GestureAction): ImageVector = when (action) {
    GestureAction.EXPAND_NOTIFICATIONS -> Icons.Rounded.Notifications
    GestureAction.OPEN_SEARCH -> Icons.Rounded.Search
    GestureAction.OPEN_DRAWER -> Icons.Rounded.Apps
    GestureAction.OPEN_SETTINGS -> Icons.Rounded.Settings
    GestureAction.OPEN_APP -> Icons.Rounded.Apps
    GestureAction.NONE -> Icons.Rounded.Apps
}
