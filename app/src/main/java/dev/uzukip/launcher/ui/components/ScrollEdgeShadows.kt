package dev.uzukip.launcher.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val DefaultShadowSize = 18.dp
private val DefaultShadowColor = Color.Black.copy(alpha = 0.24f)

/**
 * Draws soft top/bottom shadow gradients along whichever vertical edges still have
 * off-screen scrollable content.
 */
fun Modifier.verticalScrollEdgeShadows(
    canScrollTop: () -> Boolean,
    canScrollBottom: () -> Boolean,
    shadowHeight: Dp = DefaultShadowSize,
    shadowColor: Color = DefaultShadowColor
): Modifier = drawWithContent {
    drawContent()
    val edgePx = shadowHeight.toPx().coerceAtMost(size.height / 2f)
    if (edgePx <= 0f) return@drawWithContent

    if (canScrollTop()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(shadowColor, Color.Transparent),
                startY = 0f,
                endY = edgePx
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, edgePx)
        )
    }
    if (canScrollBottom()) {
        val topY = size.height - edgePx
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, shadowColor),
                startY = topY,
                endY = size.height
            ),
            topLeft = Offset(0f, topY),
            size = Size(size.width, edgePx)
        )
    }
}

fun Modifier.verticalScrollEdgeShadows(
    state: ScrollState,
    shadowHeight: Dp = DefaultShadowSize,
    shadowColor: Color = DefaultShadowColor
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { state.canScrollBackward },
    canScrollBottom = { state.canScrollForward },
    shadowHeight = shadowHeight,
    shadowColor = shadowColor
)

fun Modifier.verticalScrollEdgeShadows(
    state: LazyListState,
    reverseLayout: Boolean = false,
    shadowHeight: Dp = DefaultShadowSize,
    shadowColor: Color = DefaultShadowColor
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { if (reverseLayout) state.canScrollForward else state.canScrollBackward },
    canScrollBottom = { if (reverseLayout) state.canScrollBackward else state.canScrollForward },
    shadowHeight = shadowHeight,
    shadowColor = shadowColor
)

fun Modifier.verticalScrollEdgeShadows(
    state: LazyGridState,
    reverseLayout: Boolean = false,
    shadowHeight: Dp = DefaultShadowSize,
    shadowColor: Color = DefaultShadowColor
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { if (reverseLayout) state.canScrollForward else state.canScrollBackward },
    canScrollBottom = { if (reverseLayout) state.canScrollBackward else state.canScrollForward },
    shadowHeight = shadowHeight,
    shadowColor = shadowColor
)

/**
 * Draws soft left/right shadow gradients along whichever horizontal edges still have
 * off-screen scrollable content.
 */
fun Modifier.horizontalScrollEdgeShadows(
    state: ScrollState,
    shadowWidth: Dp = DefaultShadowSize,
    shadowColor: Color = DefaultShadowColor
): Modifier = drawWithContent {
    drawContent()
    val edgePx = shadowWidth.toPx().coerceAtMost(size.width / 2f)
    if (edgePx <= 0f) return@drawWithContent

    if (state.canScrollBackward) {
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(shadowColor, Color.Transparent),
                startX = 0f,
                endX = edgePx
            ),
            topLeft = Offset.Zero,
            size = Size(edgePx, size.height)
        )
    }
    if (state.canScrollForward) {
        val leftX = size.width - edgePx
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, shadowColor),
                startX = leftX,
                endX = size.width
            ),
            topLeft = Offset(leftX, 0f),
            size = Size(edgePx, size.height)
        )
    }
}
