package dev.uzukip.launcher.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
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
    modifier: Modifier = Modifier
) {
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceIn(96, 256) }
    val bitmapState = produceState<ImageBitmap?>(
        initialValue = null,
        key1 = app.componentKey,
        key2 = appearance.cacheKey,
        key3 = sizePx
    ) {
        value = withContext(Dispatchers.IO) {
            val drawable = appRepository.loadAppDrawable(app)
            AdaptiveIconRenderer.render(
                cacheId = app.componentKey,
                drawable = drawable,
                config = appearance,
                sizePx = sizePx
            )
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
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
}
