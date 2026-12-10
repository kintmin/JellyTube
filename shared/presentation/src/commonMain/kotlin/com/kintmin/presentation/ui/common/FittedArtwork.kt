package com.kintmin.presentation.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import coil3.Bitmap
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation
import com.kintmin.presentation.platform.blurArtworkBitmap
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.overlayScrimSoft
import okio.Path.Companion.toPath

/**
 * 그림을 자르지 않고 칸 안에 다 넣는다. 남는 자리는 같은 그림을 흐리게 깔아 메운다.
 * 크기·모양·바닥색은 [modifier] 가 정한다.
 */
@Composable
fun FittedArtwork(
    imageFileFullPath: String?,
    aspectRatio: Float?,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    if (imageFileFullPath == null) {
        AudioArtwork(imageFileFullPath = null, modifier = modifier, placeholderIconSize = 36.dp, overlay = overlay)
        return
    }

    val platformContext = LocalPlatformContext.current
    BoxWithConstraints(modifier = modifier) {
        if (leavesGap(constraints.maxWidth, constraints.maxHeight, aspectRatio)) {
            // Modifier.blur 는 Android 12 미만에서 아무 효과가 없다. 작게 읽어 직접 흐린 뒤 늘려 그린다.
            AsyncImage(
                model = ImageRequest.Builder(platformContext)
                    .data(imageFileFullPath.toPath())
                    .size(BACKDROP_SIZE_PX)
                    .transformations(BackdropBlurTransformation)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(modifier = Modifier.matchParentSize().background(overlayScrimSoft))
        }
        AsyncImage(
            model = ImageRequest.Builder(platformContext)
                .data(imageFileFullPath.toPath())
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.DISABLED)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.matchParentSize(),
        )
        overlay()
    }
}

/** 높이 한도는 키보드가 올라와도 바뀌지 않도록 칸이 아니라 창 높이로 잰다. */
@Composable
fun fittedArtworkHeight(width: Dp, aspectRatio: Float?): Dp {
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    return fittedArtworkHeight(width, windowHeight, aspectRatio)
}

internal fun fittedArtworkHeight(width: Dp, windowHeight: Dp, aspectRatio: Float?): Dp {
    val minHeight = width * (9f / 16f)
    val maxHeight = min(width, windowHeight * MAX_WINDOW_FRACTION)
    if (minHeight >= maxHeight) return maxHeight
    val height = if (aspectRatio == null || aspectRatio <= 0f) minHeight else width / aspectRatio
    return height.coerceIn(minHeight, maxHeight)
}

/** 그림을 칸에 맞춰 넣었을 때 1px 이상 빈자리가 생기는지. 비율을 모르면 생긴다고 본다. */
internal fun leavesGap(width: Int, height: Int, aspectRatio: Float?): Boolean {
    if (aspectRatio == null || aspectRatio <= 0f || width <= 0 || height <= 0) return true
    val fittedWidth = minOf(width.toFloat(), height * aspectRatio)
    val fittedHeight = minOf(height.toFloat(), width / aspectRatio)
    return width - fittedWidth >= 1f || height - fittedHeight >= 1f
}

private const val MAX_WINDOW_FRACTION = 0.45f

private const val BACKDROP_SIZE_PX = 96

private const val BACKDROP_BLUR_RADIUS_PX = 6

private object BackdropBlurTransformation : Transformation() {
    override val cacheKey: String = "artwork-backdrop-blur-$BACKDROP_BLUR_RADIUS_PX"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap = blurArtworkBitmap(input, BACKDROP_BLUR_RADIUS_PX)
}

@Preview
@Composable
private fun FittedArtworkPreview() {
    JellyTubeTheme {
        FittedArtwork(
            imageFileFullPath = null,
            aspectRatio = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(MaterialTheme.colorScheme.surface),
        )
    }
}
