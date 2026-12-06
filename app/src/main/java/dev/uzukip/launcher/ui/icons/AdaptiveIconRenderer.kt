package dev.uzukip.launcher.ui.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.PathParser
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.IconAppearanceConfig
import dev.uzukip.launcher.model.IconBackgroundMode
import dev.uzukip.launcher.model.IconShape
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object AdaptiveIconRenderer {

    // Exact scalloped flower / cookie path extracted from user's Smart Launcher 6 setup (1024x1024 viewBox).
    private const val FLOWER_PATH_DATA =
        "M 408 62 C 467 8 557 8 616 62 C 646 89 686 103 727 102 C 806 99 876 157 886 236 " +
            "C 892 276 913 313 945 338 C 1008 386 1024 475 981 543 C 959 577 952 619 961 659 " +
            "C 978 737 933 815 857 839 C 818 851 785 879 767 915 C 730 985 645 1016 571 986 " +
            "C 533 970 491 970 453 986 C 379 1016 294 985 257 915 C 239 879 206 851 167 839 " +
            "C 91 815 46 737 63 659 C 72 619 65 577 43 543 C 0 475 16 386 79 338 " +
            "C 111 313 132 276 138 236 C 148 157 218 99 297 102 C 338 103 378 89 408 62 Z"

    private val cache = LruCache<String, ImageBitmap>(256)

    fun clearCache() {
        cache.evictAll()
    }

    fun getCached(
        cacheId: String,
        config: IconAppearanceConfig,
        sizePx: Int = 192
    ): ImageBitmap? = cache.get("$cacheId:${config.cacheKey}:$sizePx")

    fun render(
        cacheId: String,
        drawable: Drawable?,
        config: IconAppearanceConfig,
        sizePx: Int = 192
    ): ImageBitmap {
        val key = "$cacheId:${config.cacheKey}:$sizePx"
        cache.get(key)?.let { return it }

        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val clipPath = buildShapePath(config.shape, sizePx.toFloat())

        val saveCount = canvas.save()
        canvas.clipPath(clipPath)

        val isAdaptive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable

        // 1. Draw adaptive background layer.
        drawBackground(canvas, sizePx.toFloat(), drawable, isAdaptive, config)

        // 2. Draw foreground / legacy icon.
        if (drawable != null) {
            drawForeground(canvas, sizePx.toFloat(), drawable, isAdaptive, config)
        }

        canvas.restoreToCount(saveCount)

        // 3. Optional luminous Liquid Glass rim stroke.
        if (config.glassBorderEnabled) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.022f).coerceAtLeast(2f)
                shader = LinearGradient(
                    0f, 0f, 0f, sizePx.toFloat(),
                    intArrayOf(0x59FFFFFF, 0x14FFFFFF, 0x33FFFFFF),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            val inset = borderPaint.strokeWidth / 2f
            val borderPath = buildShapePath(config.shape, sizePx - inset * 2f)
            val m = Matrix().apply { postTranslate(inset, inset) }
            borderPath.transform(m)
            canvas.drawPath(borderPath, borderPaint)
        }

        val imageBitmap = bitmap.asImageBitmap()
        cache.put(key, imageBitmap)
        return imageBitmap
    }

    private fun drawBackground(
        canvas: Canvas,
        size: Float,
        drawable: Drawable?,
        isAdaptive: Boolean,
        config: IconAppearanceConfig
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (config.backgroundMode) {
            IconBackgroundMode.ADAPTIVE_ORIGINAL -> {
                if (isAdaptive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val adaptive = drawable as AdaptiveIconDrawable
                    val bg = runCatching { adaptive.background?.mutate() }.getOrNull()
                    if (bg != null) {
                        // AdaptiveIconDrawable canvas is 108dp with 72dp visible viewport (ratio 1.5).
                        val pad = -(size * 0.25f).toInt()
                        val drawn = runCatching {
                            bg.setBounds(pad, pad, size.toInt() - pad, size.toInt() - pad)
                            bg.draw(canvas)
                        }.onFailure { err ->
                            CrashLogStore.log("Icons", "Adaptive background draw failed", err)
                        }.isSuccess
                        if (drawn) return
                    }
                }
                // Clean frosted dark backdrop for legacy non-adaptive icons.
                paint.shader = LinearGradient(
                    0f, 0f, 0f, size,
                    0xEE222A40.toInt(),
                    0xEE151B2B.toInt(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, size, size, paint)
            }

            IconBackgroundMode.LIQUID_GLASS_DARK -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, size,
                    0xDC20273B.toInt(),
                    0xCC111624.toInt(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, size, size, paint)
            }

            IconBackgroundMode.LIQUID_GLASS_LIGHT -> {
                paint.shader = LinearGradient(
                    0f, 0f, 0f, size,
                    0xF2F3F7FF.toInt(),
                    0xE0DCE6F7.toInt(),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, size, size, paint)
            }

            IconBackgroundMode.SOLID_CUSTOM -> {
                paint.color = config.customBackgroundColor.toInt()
                canvas.drawRect(0f, 0f, size, size, paint)
            }

            IconBackgroundMode.GRADIENT_GLASS -> {
                paint.shader = LinearGradient(
                    0f, 0f, size, size,
                    intArrayOf(0xE62A3E6B.toInt(), 0xE01A2440.toInt(), 0xE62E2547.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, size, size, paint)
            }
        }
    }

    private fun drawForeground(
        canvas: Canvas,
        size: Float,
        drawable: Drawable,
        isAdaptive: Boolean,
        config: IconAppearanceConfig
    ) {
        val scale = config.foregroundScale.coerceIn(0.75f, 1.25f)
        if (isAdaptive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val adaptive = drawable as AdaptiveIconDrawable
            val fg = runCatching { adaptive.foreground?.mutate() }.getOrNull()
            if (fg != null) {
                val baseSize = size * 1.44f * scale
                val offset = ((size - baseSize) / 2f).toInt()
                val drawn = runCatching {
                    fg.setBounds(offset, offset, offset + baseSize.toInt(), offset + baseSize.toInt())
                    fg.draw(canvas)
                }.onFailure { err ->
                    CrashLogStore.log("Icons", "Adaptive foreground draw failed", err)
                }.isSuccess
                if (drawn) return
            }
        }

        // Legacy drawable: inspect non-transparent bounds and fill ratio so full-bleed square/rounded
        // icons crop cleanly edge-to-edge to the chosen icon shape, while freeform transparent
        // silhouettes stay comfortably padded inside the backdrop.
        runCatching {
            val safeDrawable = drawable.mutate()
            val sampleSize = 64
            val sampleBitmap = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
            val sampleCanvas = Canvas(sampleBitmap)
            safeDrawable.setBounds(0, 0, sampleSize, sampleSize)
            safeDrawable.draw(sampleCanvas)

            var minX = sampleSize
            var minY = sampleSize
            var maxX = -1
            var maxY = -1
            var opaqueCount = 0
            val pixels = IntArray(sampleSize * sampleSize)
            sampleBitmap.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
            for (y in 0 until sampleSize) {
                val rowOffset = y * sampleSize
                for (x in 0 until sampleSize) {
                    val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                    if (alpha > 20) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                        if (alpha > 180) opaqueCount++
                    }
                }
            }
            sampleBitmap.recycle()

            val contentW = (maxX - minX + 1).coerceAtLeast(1)
            val contentH = (maxY - minY + 1).coerceAtLeast(1)
            val bboxArea = (contentW * contentH).toFloat()
            val fillRatio = if (maxX >= minX && maxY >= minY) opaqueCount / bboxArea else 0f
            val isFullBleedTile = config.backgroundMode == IconBackgroundMode.ADAPTIVE_ORIGINAL &&
                fillRatio >= 0.78f &&
                contentW >= sampleSize / 2 &&
                contentH >= sampleSize / 2

            if (isFullBleedTile) {
                // Scale the visible non-transparent content so it covers 100% of the icon shape
                // with a slight 6% bleed to push rounded legacy corners outside the clipPath.
                val minContentFrac = min(contentW, contentH) / sampleSize.toFloat()
                val targetSize = (size / minContentFrac) * 1.06f * scale
                val contentCenterX = (minX + maxX + 1) / (2f * sampleSize)
                val contentCenterY = (minY + maxY + 1) / (2f * sampleSize)
                val left = (size / 2f - contentCenterX * targetSize).toInt()
                val top = (size / 2f - contentCenterY * targetSize).toInt()
                safeDrawable.setBounds(left, top, left + targetSize.toInt(), top + targetSize.toInt())
                safeDrawable.draw(canvas)
            } else {
                val insetRatio = if (config.backgroundMode == IconBackgroundMode.ADAPTIVE_ORIGINAL) 0.14f else 0.18f
                val targetSize = size * (1f - insetRatio * 2f) * scale
                val offset = ((size - targetSize) / 2f).toInt()
                safeDrawable.setBounds(offset, offset, offset + targetSize.toInt(), offset + targetSize.toInt())
                safeDrawable.draw(canvas)
            }
        }.onFailure { err ->
            CrashLogStore.log("Icons", "Legacy icon draw failed", err)
        }
    }

    fun buildShapePath(shape: IconShape, size: Float): Path {
        val path = Path()
        val rect = RectF(0f, 0f, size, size)
        when (shape) {
            IconShape.FLOWER -> {
                val parsed = runCatching { PathParser.createPathFromPathData(FLOWER_PATH_DATA) }.getOrNull()
                if (parsed != null) {
                    val scale = size / 1024f
                    val matrix = Matrix().apply { setScale(scale, scale) }
                    parsed.transform(matrix)
                    return parsed
                }
                path.addOval(rect, Path.Direction.CW)
            }

            IconShape.CIRCLE -> {
                path.addOval(rect, Path.Direction.CW)
            }

            IconShape.ROUNDED_SQUARE -> {
                val r = size * 0.26f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }

            IconShape.SQUIRCLE -> {
                val half = size / 2f
                val ctrl = size * 0.08f
                path.moveTo(half, 0f)
                path.cubicTo(size - ctrl, 0f, size, ctrl, size, half)
                path.cubicTo(size, size - ctrl, size - ctrl, size, half, size)
                path.cubicTo(ctrl, size, 0f, size - ctrl, 0f, half)
                path.cubicTo(0f, ctrl, ctrl, 0f, half, 0f)
                path.close()
            }

            IconShape.TEARDROP -> {
                val big = size * 0.5f
                val corner = size * 0.14f
                val radii = floatArrayOf(
                    big, big,
                    big, big,
                    corner, corner,
                    big, big
                )
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }

            IconShape.HEXAGON -> {
                val cx = size / 2f
                val cy = size / 2f
                val r = min(cx, cy) * 0.96f
                for (i in 0 until 6) {
                    val angle = Math.toRadians((60.0 * i) - 90.0)
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
        return path
    }
}
