package dev.uzukip.launcher.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.uzukip.launcher.model.IconShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.uzukip.launcher.data.AppRepository
import dev.uzukip.launcher.data.CustomIconImageStore
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import dev.uzukip.launcher.diagnostics.CrashLogStore
import dev.uzukip.launcher.model.AppInfo
import dev.uzukip.launcher.model.IconAppearanceConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AdaptiveAppIcon(
    app: AppInfo,
    appRepository: AppRepository,
    appearance: IconAppearanceConfig,
    size: Dp = 54.dp,
    badgeCount: Int = 0,
    showBadgeCount: Boolean = false,
    highlightNew: Boolean = false,
    modifier: Modifier = Modifier
) {
    val customIcon = app.customIcon
    val rawPx = with(LocalDensity.current) { size.roundToPx() }
    val sizePx = AdaptiveIconRenderer.bucketSizePx(rawPx)
    val generation = AdaptiveIconRenderer.generationOf(app.packageName)
    val cached = remember(app.componentKey, appearance.cacheKey, sizePx, customIcon, generation) {
        if (customIcon != null) null
        else AdaptiveIconRenderer.getCached(app.componentKey, appearance, sizePx, generation)
    }
    val bitmapState = produceState(
        initialValue = cached,
        app.componentKey,
        appearance.cacheKey,
        sizePx,
        customIcon?.cacheKey,
        generation
    ) {
        if (customIcon != null) {
            value = null
            return@produceState
        }
        if (cached != null) {
            value = cached
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                AdaptiveIconRenderer.getCached(app.componentKey, appearance, sizePx, generation)
                    ?: AdaptiveIconRenderer.render(
                        cacheId = app.componentKey,
                        drawable = appRepository.loadAppDrawable(app),
                        config = appearance,
                        sizePx = sizePx,
                        generation = generation
                    )
            }.onFailure { err ->
                CrashLogStore.log("Icons", "Failed to render icon for ${app.componentKey}", err)
            }.getOrNull()
        }
    }

    val context = LocalContext.current
    val imageFile = customIcon?.imageFile
    val customImage by produceState<ImageBitmap?>(
        initialValue = imageFile?.let { CustomIconImageStore.cachedOrNull(it) },
        imageFile
    ) {
        value = imageFile?.let { name -> withContext(Dispatchers.IO) { CustomIconImageStore.load(context, name) } }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        val pictureIcon = customImage
        if (customIcon != null && pictureIcon != null) {
            val iconShape = remember(appearance.shape) { appearance.shape.toComposeShape() }
            Image(
                bitmap = pictureIcon,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(iconShape)
                    .then(
                        if (appearance.glassBorderEnabled) {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.28f), iconShape)
                        } else {
                            Modifier
                        }
                    )
            )
        } else if (customIcon != null) {
            val bgColor = Color(customIcon.backgroundColor.toInt())
            val fgColor = if (bgColor.luminance() > 0.55f) Color(0xFF121622) else Color.White
            val iconShape = remember(appearance.shape) { appearance.shape.toComposeShape() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(iconShape)
                    .background(bgColor)
                    .then(
                        if (appearance.glassBorderEnabled) {
                            Modifier.border(1.dp, Color.White.copy(alpha = 0.28f), iconShape)
                        } else {
                            Modifier
                        }
                    )
                    .semantics { contentDescription = app.label },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LauncherIconGlyphs.resolve(customIcon.glyphKey),
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        } else {
            val bmp = bitmapState.value
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0x55222A40)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (badgeCount > 0) {
            val scheme = MaterialTheme.colorScheme
            if (showBadgeCount) {
                val label = if (badgeCount > 99) "99+" else badgeCount.toString()
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                        .clip(CircleShape)
                        .background(scheme.error)
                        .border(1.5.dp, scheme.surface, CircleShape)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = scheme.onError,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 10.sp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 1.dp, y = (-1).dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(scheme.error)
                        .border(1.5.dp, scheme.surface, CircleShape)
                )
            }
        } else if (highlightNew) {
            val scheme = MaterialTheme.colorScheme
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 1.dp, y = (-1).dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(scheme.tertiary)
                    .border(1.5.dp, scheme.surface, CircleShape)
            )
        }
    }
}

fun IconShape.toComposeShape(): Shape = GenericShape { shapeSize, _ ->
    val side = minOf(shapeSize.width, shapeSize.height)
    if (side > 0f) {
        addPath(AdaptiveIconRenderer.buildShapePath(this@toComposeShape, side).asComposePath())
    }
}
