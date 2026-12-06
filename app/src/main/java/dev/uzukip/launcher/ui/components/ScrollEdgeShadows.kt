package dev.uzukip.launcher.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DefaultFadeSize = 32.dp

/**
 * Smoothly fades content alpha to transparent along whichever vertical edges still have
 * off-screen scrollable content, eliminating hard clip cuts on any background.
 */
fun Modifier.verticalScrollEdgeShadows(
    canScrollTop: () -> Boolean,
    canScrollBottom: () -> Boolean,
    shadowHeight: Dp = DefaultFadeSize
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val edgePx = shadowHeight.toPx().coerceAtMost(size.height / 3f)
        if (edgePx <= 0f) return@drawWithContent

        if (canScrollTop()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.55f to Color.Black.copy(alpha = 0.72f),
                    1f to Color.Black,
                    startY = 0f,
                    endY = edgePx
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, edgePx),
                blendMode = BlendMode.DstIn
            )
        }
        if (canScrollBottom()) {
            val topY = size.height - edgePx
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black,
                    0.45f to Color.Black.copy(alpha = 0.72f),
                    1f to Color.Transparent,
                    startY = topY,
                    endY = size.height
                ),
                topLeft = Offset(0f, topY),
                size = Size(size.width, edgePx),
                blendMode = BlendMode.DstIn
            )
        }
    }

fun Modifier.verticalScrollEdgeShadows(
    state: ScrollState,
    shadowHeight: Dp = DefaultFadeSize
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { state.canScrollBackward },
    canScrollBottom = { state.canScrollForward },
    shadowHeight = shadowHeight
)

fun Modifier.verticalScrollEdgeShadows(
    state: LazyListState,
    reverseLayout: Boolean = false,
    shadowHeight: Dp = DefaultFadeSize
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { if (reverseLayout) state.canScrollForward else state.canScrollBackward },
    canScrollBottom = { if (reverseLayout) state.canScrollBackward else state.canScrollForward },
    shadowHeight = shadowHeight
)

fun Modifier.verticalScrollEdgeShadows(
    state: LazyGridState,
    reverseLayout: Boolean = false,
    shadowHeight: Dp = DefaultFadeSize
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { if (reverseLayout) state.canScrollForward else state.canScrollBackward },
    canScrollBottom = { if (reverseLayout) state.canScrollBackward else state.canScrollForward },
    shadowHeight = shadowHeight
)

/**
 * Smoothly fades content alpha to transparent along whichever horizontal edges still have
 * off-screen scrollable content.
 */
fun Modifier.horizontalScrollEdgeShadows(
    state: ScrollState,
    shadowWidth: Dp = DefaultFadeSize
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val edgePx = shadowWidth.toPx().coerceAtMost(size.width / 3f)
        if (edgePx <= 0f) return@drawWithContent

        if (state.canScrollBackward) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.55f to Color.Black.copy(alpha = 0.72f),
                    1f to Color.Black,
                    startX = 0f,
                    endX = edgePx
                ),
                topLeft = Offset.Zero,
                size = Size(edgePx, size.height),
                blendMode = BlendMode.DstIn
            )
        }
        if (state.canScrollForward) {
            val leftX = size.width - edgePx
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black,
                    0.45f to Color.Black.copy(alpha = 0.72f),
                    1f to Color.Transparent,
                    startX = leftX,
                    endX = size.width
                ),
                topLeft = Offset(leftX, 0f),
                size = Size(edgePx, size.height),
                blendMode = BlendMode.DstIn
            )
        }
    }
