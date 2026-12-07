package dev.uzukip.launcher.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

private val DefaultFadeSize = 16.dp
private val DefaultIndicatorWidth = 3.dp
private val DefaultIndicatorEndInset = 3.dp
private val DefaultIndicatorVerticalInset = 8.dp
private val MinWidthForIndicator = 96.dp
private val DefaultScrollIndicatorColor = Color(0xFF949DB0).copy(alpha = 0.50f)

data class ScrollThumbMetrics(
    val topFraction: Float,
    val heightFraction: Float
)

internal fun computeScrollThumbMetrics(
    scrollFraction: Float,
    viewportFraction: Float,
    reverseLayout: Boolean = false
): ScrollThumbMetrics {
    val thumbHeight = viewportFraction.coerceIn(0.14f, 0.85f)
    val clampedScroll = scrollFraction.coerceIn(0f, 1f)
    val visualScroll = if (reverseLayout) 1f - clampedScroll else clampedScroll
    val top = visualScroll * (1f - thumbHeight)
    return ScrollThumbMetrics(
        topFraction = top.coerceIn(0f, 1f - thumbHeight),
        heightFraction = thumbHeight
    )
}

private fun ScrollState.thumbMetricsOrNull(): ScrollThumbMetrics? {
    if (!canScrollBackward && !canScrollForward) return null
    val maxScroll = maxValue
    val viewport = viewportSize
    if (maxScroll <= 0 || viewport <= 0) return null
    val total = (viewport + maxScroll).toFloat()
    return computeScrollThumbMetrics(
        scrollFraction = value.toFloat() / maxScroll.toFloat(),
        viewportFraction = viewport.toFloat() / total
    )
}

private fun LazyListState.thumbMetricsOrNull(reverseLayout: Boolean): ScrollThumbMetrics? {
    if (!canScrollBackward && !canScrollForward) return null
    val info = layoutInfo
    val totalItems = info.totalItemsCount
    val visibleItems = info.visibleItemsInfo
    if (totalItems <= 0 || visibleItems.isEmpty()) return null
    val avgItemSize = (visibleItems.sumOf { it.size }.toFloat() / visibleItems.size).coerceAtLeast(1f)
    val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
    val visibleSpan = (viewportHeight / avgItemSize).coerceIn(1f, totalItems.toFloat())
    val firstOffsetFraction = (firstVisibleItemScrollOffset / avgItemSize).coerceIn(0f, 1f)
    val maxScrollItems = (totalItems - visibleSpan).coerceAtLeast(0.001f)
    val rawFraction = (firstVisibleItemIndex.toFloat() + firstOffsetFraction) / maxScrollItems
    return computeScrollThumbMetrics(
        scrollFraction = rawFraction,
        viewportFraction = visibleSpan / totalItems.toFloat(),
        reverseLayout = reverseLayout
    )
}

private fun LazyGridState.thumbMetricsOrNull(reverseLayout: Boolean): ScrollThumbMetrics? {
    if (!canScrollBackward && !canScrollForward) return null
    val info = layoutInfo
    val totalItems = info.totalItemsCount
    val visibleItems = info.visibleItemsInfo
    if (totalItems <= 0 || visibleItems.isEmpty()) return null

    val rowGroups = visibleItems.groupBy { it.offset.y }
    val columns = rowGroups.values.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
    val avgRowHeight = (rowGroups.values.sumOf { row ->
        row.maxOfOrNull { it.size.height } ?: 0
    }.toFloat() / rowGroups.size.coerceAtLeast(1)).coerceAtLeast(1f)

    val totalRows = ceil(totalItems / columns.toFloat()).coerceAtLeast(1f)
    val viewportHeight = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)
    val visibleRows = (viewportHeight / avgRowHeight).coerceIn(1f, totalRows)
    val firstRow = (firstVisibleItemIndex / columns).toFloat()
    val firstRowOffsetFraction = (firstVisibleItemScrollOffset / avgRowHeight).coerceIn(0f, 1f)
    val maxScrollRows = (totalRows - visibleRows).coerceAtLeast(0.001f)
    val rawFraction = (firstRow + firstRowOffsetFraction) / maxScrollRows

    return computeScrollThumbMetrics(
        scrollFraction = rawFraction,
        viewportFraction = visibleRows / totalRows,
        reverseLayout = reverseLayout
    )
}

/**
 * Smoothly fades content alpha to transparent along whichever vertical edges still have
 * off-screen scrollable content, eliminating hard clip cuts on any background, and
 * optionally draws a subtle vertical scroll indicator on the trailing edge.
 */
fun Modifier.verticalScrollEdgeShadows(
    canScrollTop: () -> Boolean,
    canScrollBottom: () -> Boolean,
    shadowHeight: Dp = DefaultFadeSize,
    showScrollIndicator: Boolean = true,
    indicatorColor: Color = DefaultScrollIndicatorColor,
    scrollThumbMetrics: (() -> ScrollThumbMetrics?)? = null
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val edgePx = shadowHeight.toPx().coerceAtMost(size.height / 3f)
        if (edgePx > 0f) {
            if (canScrollTop()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.5f to Color.Black.copy(alpha = 0.78f),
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
                        0.5f to Color.Black.copy(alpha = 0.78f),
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

        if (showScrollIndicator && scrollThumbMetrics != null && size.width >= MinWidthForIndicator.toPx()) {
            val metrics = scrollThumbMetrics()
            if (metrics != null) {
                val verticalInset = DefaultIndicatorVerticalInset.toPx()
                val trackHeight = (size.height - verticalInset * 2f).coerceAtLeast(0f)
                if (trackHeight > 0f) {
                    val thumbWidth = DefaultIndicatorWidth.toPx()
                    val endInset = DefaultIndicatorEndInset.toPx()
                    val thumbHeight = (trackHeight * metrics.heightFraction).coerceAtLeast(18.dp.toPx()).coerceAtMost(trackHeight)
                    val maxTop = (trackHeight - thumbHeight).coerceAtLeast(0f)
                    val normalizedProgress = if (metrics.heightFraction < 1f) {
                        (metrics.topFraction / (1f - metrics.heightFraction)).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val thumbTop = verticalInset + maxTop * normalizedProgress
                    val thumbLeft = size.width - endInset - thumbWidth
                    val radius = thumbWidth / 2f
                    drawRoundRect(
                        color = indicatorColor,
                        topLeft = Offset(thumbLeft, thumbTop),
                        size = Size(thumbWidth, thumbHeight),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                }
            }
        }
    }

fun Modifier.verticalScrollEdgeShadows(
    state: ScrollState,
    shadowHeight: Dp = DefaultFadeSize,
    showScrollIndicator: Boolean = true,
    indicatorColor: Color = DefaultScrollIndicatorColor
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { state.canScrollBackward },
    canScrollBottom = { state.canScrollForward },
    shadowHeight = shadowHeight,
    showScrollIndicator = showScrollIndicator,
    indicatorColor = indicatorColor,
    scrollThumbMetrics = { state.thumbMetricsOrNull() }
)

fun Modifier.verticalScrollEdgeShadows(
    state: LazyListState,
    reverseLayout: Boolean = false,
    shadowHeight: Dp = DefaultFadeSize,
    showScrollIndicator: Boolean = true,
    indicatorColor: Color = DefaultScrollIndicatorColor
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { if (reverseLayout) state.canScrollForward else state.canScrollBackward },
    canScrollBottom = { if (reverseLayout) state.canScrollBackward else state.canScrollForward },
    shadowHeight = shadowHeight,
    showScrollIndicator = showScrollIndicator,
    indicatorColor = indicatorColor,
    scrollThumbMetrics = { state.thumbMetricsOrNull(reverseLayout) }
)

fun Modifier.verticalScrollEdgeShadows(
    state: LazyGridState,
    reverseLayout: Boolean = false,
    shadowHeight: Dp = DefaultFadeSize,
    showScrollIndicator: Boolean = true,
    indicatorColor: Color = DefaultScrollIndicatorColor
): Modifier = verticalScrollEdgeShadows(
    canScrollTop = { if (reverseLayout) state.canScrollForward else state.canScrollBackward },
    canScrollBottom = { if (reverseLayout) state.canScrollBackward else state.canScrollForward },
    shadowHeight = shadowHeight,
    showScrollIndicator = showScrollIndicator,
    indicatorColor = indicatorColor,
    scrollThumbMetrics = { state.thumbMetricsOrNull(reverseLayout) }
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
                    0.5f to Color.Black.copy(alpha = 0.78f),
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
                    0.5f to Color.Black.copy(alpha = 0.78f),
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
