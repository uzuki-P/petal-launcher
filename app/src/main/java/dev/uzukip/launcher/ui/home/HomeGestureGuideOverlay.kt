package dev.uzukip.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.GestureAction
import dev.uzukip.launcher.model.GestureGuideStyle
import dev.uzukip.launcher.model.LauncherSettings
import dev.uzukip.launcher.ui.LauncherUiState
import dev.uzukip.launcher.ui.icons.AdaptiveAppIcon
import dev.uzukip.launcher.ui.theme.GlassColors
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

enum class GestureDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

enum class GestureGuidePlacement {
    ABOVE,
    LEFT_OF_FINGER,
    RIGHT_OF_FINGER
}

data class GestureGuidePosition(
    val leftPx: Float,
    val topPx: Float,
    val placement: GestureGuidePlacement
)

data class GestureGuideState(
    val visible: Boolean = false,
    val activeDirection: GestureDirection? = null,
    val progress: Float = 0f,
    val pointerX: Float = 0f,
    val pointerY: Float = 0f
) {
    val isArmed: Boolean
        get() = visible && activeDirection != null && progress >= 1f
}

internal fun computeGestureGuideState(
    totalX: Float,
    totalY: Float,
    thresholdPx: Float,
    showSlopPx: Float,
    pointerX: Float = 0f,
    pointerY: Float = 0f
): GestureGuideState {
    val distance = hypot(totalX.toDouble(), totalY.toDouble()).toFloat()
    if (distance < showSlopPx || thresholdPx <= 0f) {
        return GestureGuideState(
            visible = false,
            pointerX = pointerX,
            pointerY = pointerY
        )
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
        progress = (axisDistance / thresholdPx).coerceIn(0f, 1f),
        pointerX = pointerX,
        pointerY = pointerY
    )
}

internal fun computeGestureGuidePosition(
    fingerX: Float,
    fingerY: Float,
    containerWidthPx: Float,
    containerHeightPx: Float,
    clusterWidthPx: Float,
    clusterHeightPx: Float,
    safeTopPx: Float,
    safeBottomPx: Float,
    safeHorizontalPx: Float,
    aboveClearancePx: Float,
    sideClearancePx: Float,
    rightHanded: Boolean = true
): GestureGuidePosition {
    val minX = safeHorizontalPx
    val maxX = (containerWidthPx - safeHorizontalPx - clusterWidthPx).coerceAtLeast(minX)
    val minY = safeTopPx
    val maxY = (containerHeightPx - safeBottomPx - clusterHeightPx).coerceAtLeast(minY)

    val aboveTop = fingerY - aboveClearancePx - clusterHeightPx
    if (aboveTop >= minY) {
        val left = (fingerX - clusterWidthPx / 2f).coerceIn(minX, maxX)
        return GestureGuidePosition(
            leftPx = left,
            topPx = aboveTop.coerceIn(minY, maxY),
            placement = GestureGuidePlacement.ABOVE
        )
    }

    val centeredTop = (fingerY - clusterHeightPx / 2f).coerceIn(minY, maxY)
    val leftSideX = fingerX - sideClearancePx - clusterWidthPx
    val rightSideX = fingerX + sideClearancePx
    val fitsLeft = leftSideX >= minX
    val fitsRight = rightSideX <= maxX

    val chosenPlacement = if (rightHanded) {
        when {
            fitsLeft -> GestureGuidePlacement.LEFT_OF_FINGER
            fitsRight -> GestureGuidePlacement.RIGHT_OF_FINGER
            fingerX >= containerWidthPx / 2f -> GestureGuidePlacement.LEFT_OF_FINGER
            else -> GestureGuidePlacement.RIGHT_OF_FINGER
        }
    } else {
        when {
            fitsRight -> GestureGuidePlacement.RIGHT_OF_FINGER
            fitsLeft -> GestureGuidePlacement.LEFT_OF_FINGER
            fingerX <= containerWidthPx / 2f -> GestureGuidePlacement.RIGHT_OF_FINGER
            else -> GestureGuidePlacement.LEFT_OF_FINGER
        }
    }

    val chosenX = when (chosenPlacement) {
        GestureGuidePlacement.LEFT_OF_FINGER -> leftSideX.coerceIn(minX, maxX)
        GestureGuidePlacement.RIGHT_OF_FINGER -> rightSideX.coerceIn(minX, maxX)
        GestureGuidePlacement.ABOVE -> (fingerX - clusterWidthPx / 2f).coerceIn(minX, maxX)
    }

    return GestureGuidePosition(
        leftPx = chosenX,
        topPx = centeredTop,
        placement = chosenPlacement
    )
}

private val ClusterSizeDp = 172.dp
private val ArmSizeDp = 58.dp
private val CenterHubSizeDp = 38.dp
private val AboveClearanceDp = 52.dp
private val SideClearanceDp = 48.dp
private val EdgeMarginDp = 12.dp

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

    when (settings.gestureGuideStyle) {
        GestureGuideStyle.FLOATING -> FloatingGestureGuide(
            guideState = guideState,
            uiState = uiState,
            appRepository = appRepository,
            hiddenPackages = hiddenPackages,
            hasAnyBoundGesture = hasAnyBoundGesture,
            modifier = modifier
        )
        GestureGuideStyle.EDGE -> EdgeGestureGuide(
            guideState = guideState,
            uiState = uiState,
            appRepository = appRepository,
            hiddenPackages = hiddenPackages,
            hasAnyBoundGesture = hasAnyBoundGesture,
            modifier = modifier
        )
        GestureGuideStyle.OFF -> Unit
    }
}

@Composable
private fun FloatingGestureGuide(
    guideState: GestureGuideState,
    uiState: LauncherUiState,
    appRepository: AppRepository,
    hiddenPackages: Set<String>,
    hasAnyBoundGesture: Boolean,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    var lastVisibleState by remember { mutableStateOf(guideState) }
    if (guideState.visible) {
        lastVisibleState = guideState
    }
    val displayState = if (guideState.visible) guideState else lastVisibleState

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val containerWidthPx = constraints.maxWidth.toFloat()
        val containerHeightPx = constraints.maxHeight.toFloat()
        val clusterSizePx = with(density) { ClusterSizeDp.toPx() }
        val edgeMarginPx = with(density) { EdgeMarginDp.toPx() }
        val safeTopPx = WindowInsets.statusBars.getTop(density).toFloat() + edgeMarginPx
        val safeBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat() + edgeMarginPx
        val aboveClearancePx = with(density) { AboveClearanceDp.toPx() }
        val sideClearancePx = with(density) { SideClearanceDp.toPx() }

        val targetPos = computeGestureGuidePosition(
            fingerX = displayState.pointerX,
            fingerY = displayState.pointerY,
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            clusterWidthPx = clusterSizePx,
            clusterHeightPx = clusterSizePx,
            safeTopPx = safeTopPx,
            safeBottomPx = safeBottomPx,
            safeHorizontalPx = edgeMarginPx,
            aboveClearancePx = aboveClearancePx,
            sideClearancePx = sideClearancePx,
            rightHanded = true
        )

        val targetRelX = targetPos.leftPx - displayState.pointerX
        val targetRelY = targetPos.topPx - displayState.pointerY
        val relX = remember { Animatable(targetRelX) }
        val relY = remember { Animatable(targetRelY) }
        var wasVisible by remember { mutableStateOf(false) }

        LaunchedEffect(guideState.visible, targetRelX, targetRelY) {
            if (guideState.visible && !wasVisible) {
                relX.snapTo(targetRelX)
                relY.snapTo(targetRelY)
            } else if (guideState.visible) {
                launch { relX.animateTo(targetRelX, animationSpec = tween(120)) }
                launch { relY.animateTo(targetRelY, animationSpec = tween(120)) }
            }
            wasVisible = guideState.visible
        }

        val maxOffsetX = (containerWidthPx - edgeMarginPx - clusterSizePx).coerceAtLeast(edgeMarginPx)
        val maxOffsetY = (containerHeightPx - safeBottomPx - clusterSizePx).coerceAtLeast(safeTopPx)
        val effectiveRelX = if (guideState.visible && !wasVisible) targetRelX else relX.value
        val effectiveRelY = if (guideState.visible && !wasVisible) targetRelY else relY.value
        val renderedLeftPx = (displayState.pointerX + effectiveRelX).coerceIn(edgeMarginPx, maxOffsetX)
        val renderedTopPx = (displayState.pointerY + effectiveRelY).coerceIn(safeTopPx, maxOffsetY)

        AnimatedVisibility(
            visible = guideState.visible && hasAnyBoundGesture,
            enter = fadeIn(tween(90)) + scaleIn(tween(110), initialScale = 0.88f),
            exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.90f),
            modifier = Modifier.offset {
                IntOffset(renderedLeftPx.roundToInt(), renderedTopPx.roundToInt())
            }
        ) {
            Box(modifier = Modifier.size(ClusterSizeDp)) {
                if (settings.swipeUpAction != GestureAction.NONE) {
                    GestureDirectionNode(
                        direction = GestureDirection.UP,
                        action = settings.swipeUpAction,
                        app = resolveGestureApp(uiState, settings.swipeUpAppPackage, hiddenPackages),
                        appRepository = appRepository,
                        settings = settings,
                        isActive = displayState.activeDirection == GestureDirection.UP,
                        isArmed = displayState.isArmed && displayState.activeDirection == GestureDirection.UP,
                        progress = if (displayState.activeDirection == GestureDirection.UP) displayState.progress else 0f,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
                if (settings.swipeDownAction != GestureAction.NONE) {
                    GestureDirectionNode(
                        direction = GestureDirection.DOWN,
                        action = settings.swipeDownAction,
                        app = resolveGestureApp(uiState, settings.swipeDownAppPackage, hiddenPackages),
                        appRepository = appRepository,
                        settings = settings,
                        isActive = displayState.activeDirection == GestureDirection.DOWN,
                        isArmed = displayState.isArmed && displayState.activeDirection == GestureDirection.DOWN,
                        progress = if (displayState.activeDirection == GestureDirection.DOWN) displayState.progress else 0f,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
                if (settings.swipeLeftAction != GestureAction.NONE) {
                    GestureDirectionNode(
                        direction = GestureDirection.LEFT,
                        action = settings.swipeLeftAction,
                        app = resolveGestureApp(uiState, settings.swipeLeftAppPackage, hiddenPackages),
                        appRepository = appRepository,
                        settings = settings,
                        isActive = displayState.activeDirection == GestureDirection.LEFT,
                        isArmed = displayState.isArmed && displayState.activeDirection == GestureDirection.LEFT,
                        progress = if (displayState.activeDirection == GestureDirection.LEFT) displayState.progress else 0f,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )
                }
                if (settings.swipeRightAction != GestureAction.NONE) {
                    GestureDirectionNode(
                        direction = GestureDirection.RIGHT,
                        action = settings.swipeRightAction,
                        app = resolveGestureApp(uiState, settings.swipeRightAppPackage, hiddenPackages),
                        appRepository = appRepository,
                        settings = settings,
                        isActive = displayState.activeDirection == GestureDirection.RIGHT,
                        isArmed = displayState.isArmed && displayState.activeDirection == GestureDirection.RIGHT,
                        progress = if (displayState.activeDirection == GestureDirection.RIGHT) displayState.progress else 0f,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }

                GestureCenterHub(
                    activeDirection = displayState.activeDirection,
                    progress = displayState.progress,
                    isArmed = displayState.isArmed,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun EdgeGestureGuide(
    guideState: GestureGuideState,
    uiState: LauncherUiState,
    appRepository: AppRepository,
    hiddenPackages: Set<String>,
    hasAnyBoundGesture: Boolean,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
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
private fun GestureCenterHub(
    activeDirection: GestureDirection?,
    progress: Float,
    isArmed: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val maxPuckTravelPx = with(density) { 6.dp.toPx() }
    val targetShiftX = when (activeDirection) {
        GestureDirection.LEFT -> -progress * maxPuckTravelPx
        GestureDirection.RIGHT -> progress * maxPuckTravelPx
        else -> 0f
    }
    val targetShiftY = when (activeDirection) {
        GestureDirection.UP -> -progress * maxPuckTravelPx
        GestureDirection.DOWN -> progress * maxPuckTravelPx
        else -> 0f
    }
    val shiftX by animateFloatAsState(
        targetValue = targetShiftX,
        animationSpec = tween(70),
        label = "gestureHubShiftX"
    )
    val shiftY by animateFloatAsState(
        targetValue = targetShiftY,
        animationSpec = tween(70),
        label = "gestureHubShiftY"
    )

    val ringColor = if (isArmed) scheme.primary else GlassColors.AccentSoft
    val puckBg = if (isArmed) scheme.primary else Color(0xE6222B40)
    val arrowTint = if (isArmed) scheme.onPrimary else GlassColors.AccentSoft

    Box(
        modifier = modifier
            .size(CenterHubSizeDp)
            .clip(CircleShape)
            .background(Color(0xD9121726))
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.dp.toPx()
            drawArc(
                color = ringColor.copy(alpha = if (isArmed) 1f else 0.85f),
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = shiftX
                    translationY = shiftY
                }
                .size(22.dp)
                .clip(CircleShape)
                .background(puckBg),
            contentAlignment = Alignment.Center
        ) {
            if (activeDirection != null) {
                Icon(
                    imageVector = directionArrowIcon(activeDirection),
                    contentDescription = null,
                    tint = arrowTint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GestureDirectionNode(
    direction: GestureDirection,
    action: GestureAction,
    app: AppInfo?,
    appRepository: AppRepository,
    settings: LauncherSettings,
    isActive: Boolean,
    isArmed: Boolean,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scale by animateFloatAsState(
        targetValue = when {
            isArmed -> 1.10f
            isActive -> 1.04f
            else -> 0.94f
        },
        animationSpec = tween(100),
        label = "gestureNodeScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = when {
            isArmed -> 1f
            isActive -> 0.96f
            else -> 0.66f
        },
        animationSpec = tween(100),
        label = "gestureNodeAlpha"
    )
    val nudgePx = with(density) { (4.dp * progress.coerceIn(0f, 1f)).toPx() }
    val nudgeX = when (direction) {
        GestureDirection.LEFT -> -nudgePx
        GestureDirection.RIGHT -> nudgePx
        else -> 0f
    }
    val nudgeY = when (direction) {
        GestureDirection.UP -> -nudgePx
        GestureDirection.DOWN -> nudgePx
        else -> 0f
    }

    val tileShape = RoundedCornerShape(18.dp)
    val bgColor = when {
        isArmed -> scheme.primaryContainer.copy(alpha = 0.96f)
        isActive -> Color(0xEB1B2336)
        else -> Color(0xCC121726)
    }
    val borderColor = when {
        isArmed -> scheme.primary
        isActive -> GlassColors.AccentSoft.copy(alpha = 0.78f)
        else -> Color.White.copy(alpha = 0.16f)
    }
    val fgColor = if (isArmed) scheme.onPrimaryContainer else GlassColors.TextPrimary

    val label = if (action == GestureAction.OPEN_APP) {
        app?.label ?: "App"
    } else {
        when (action) {
            GestureAction.EXPAND_NOTIFICATIONS -> "Notify"
            GestureAction.OPEN_SEARCH -> "Search"
            GestureAction.OPEN_DRAWER -> "Drawer"
            GestureAction.OPEN_SETTINGS -> "Settings"
            GestureAction.OPEN_APP -> "App"
            GestureAction.NONE -> ""
        }
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = nudgeX
                translationY = nudgeY
            }
            .alpha(contentAlpha)
            .size(ArmSizeDp)
            .clip(tileShape)
            .background(bgColor)
            .border(if (isArmed) 1.5.dp else 1.dp, borderColor, tileShape)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
    ) {
        if (action == GestureAction.OPEN_APP && app != null) {
            AdaptiveAppIcon(
                app = app,
                appRepository = appRepository,
                appearance = settings.iconAppearance,
                size = 26.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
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

    val arrowIcon = directionArrowIcon(direction)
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

private fun directionArrowIcon(direction: GestureDirection): ImageVector = when (direction) {
    GestureDirection.UP -> Icons.Rounded.KeyboardArrowUp
    GestureDirection.DOWN -> Icons.Rounded.KeyboardArrowDown
    GestureDirection.LEFT -> Icons.Rounded.KeyboardArrowLeft
    GestureDirection.RIGHT -> Icons.Rounded.KeyboardArrowRight
}

private fun gestureActionIcon(action: GestureAction): ImageVector = when (action) {
    GestureAction.EXPAND_NOTIFICATIONS -> Icons.Rounded.Notifications
    GestureAction.OPEN_SEARCH -> Icons.Rounded.Search
    GestureAction.OPEN_DRAWER -> Icons.Rounded.Apps
    GestureAction.OPEN_SETTINGS -> Icons.Rounded.Settings
    GestureAction.OPEN_APP -> Icons.Rounded.Apps
    GestureAction.NONE -> Icons.Rounded.Apps
}
