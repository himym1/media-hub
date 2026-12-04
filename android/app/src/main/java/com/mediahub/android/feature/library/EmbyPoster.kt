package com.mediahub.android.feature.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Lucide
import com.mediahub.android.core.designsystem.MediaHubColors
import com.mediahub.android.core.designsystem.MediaHubIcon
import com.mediahub.android.core.image.PosterLoader

@Composable
internal fun EmbyPoster(
    itemId: String,
    loader: PosterLoader,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val image by produceState(initialValue = loader.cached(itemId), itemId, loader) {
        if (value == null) value = loader.load(itemId)
    }
    val posterModifier = modifier.aspectRatio(2f / 3f)
    if (image != null) {
        Image(
            bitmap = requireNotNull(image),
            contentDescription = contentDescription,
            modifier = posterModifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = posterModifier.background(MediaHubColors.SurfaceInput),
            contentAlignment = Alignment.Center,
        ) {
            MediaHubIcon(
                imageVector = Lucide.Film,
                contentDescription = null,
                tint = MediaHubColors.TextFaint,
                modifier = Modifier.fillMaxSize(0.32f),
            )
        }
    }
}

/**
 * 复用已缓存海报渲染详情页顶部电影氛围背景：模糊、降暗并平滑融入画布底色，不产生额外网络请求。
 */
@Composable
internal fun EmbyAmbientBackdrop(
    itemId: String,
    loader: PosterLoader,
    fadeToColor: Color = MediaHubColors.Canvas,
    modifier: Modifier = Modifier,
) {
    val image by produceState(initialValue = loader.cached(itemId), itemId, loader) {
        if (value == null) value = loader.load(itemId)
    }
    Box(modifier = modifier) {
        if (image != null) {
            Image(
                bitmap = requireNotNull(image),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp)
                    .alpha(0.30f),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to fadeToColor.copy(alpha = 0.25f),
                        0.55f to fadeToColor.copy(alpha = 0.72f),
                        1f to fadeToColor,
                    ),
                ),
        )
    }
}
