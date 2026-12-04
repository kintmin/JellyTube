package com.kintmin.presentation.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.kintmin.domain.app_setting.model.ListeningModeCover
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.theme.artworkBackdropFallback
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun RainEffectSurface(
    coverImagePath: String?,
    cover: ListeningModeCover,
    shiftX: Float,
    shiftY: Float,
    glass: List<RainEffectGlass>,
    settings: RainEffectSettings,
    isFront: Boolean,
    glitch: RainEffectGlitch?,
    onCoverAspect: (Float) -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier,
) {
    val latestOnUnavailable by rememberUpdatedState(onUnavailable)
    val context = LocalContext.current
    val effectView = remember(context, isFront) {
        RainEffectView(context, isFront).also { it.onUnavailable = { latestOnUnavailable() } }
    }
    val readsCover = settings.readsCover(isFront)
    val pixels by produceState<RainCover?>(null, coverImagePath, readsCover) {
        value = withContext(Dispatchers.IO) { decodeCover(coverImagePath.takeIf { readsCover }) }
    }

    AndroidView(
        modifier = modifier,
        factory = { effectView },
        update = { view ->
            view.setView(cover.zoom, cover.centerX, cover.centerY, shiftX, shiftY)
            view.setGlass(glass.toFlatArray())
            view.setEffects(settings)
            view.setGlitch(glitch)
        },
    )
    LaunchedEffect(effectView, pixels) {
        val decoded = pixels ?: return@LaunchedEffect
        onCoverAspect(decoded.width / decoded.height.toFloat())
        effectView.setCover(decoded)
    }
}

private fun List<RainEffectGlass>.toFlatArray(): FloatArray =
    flatMap { listOf(it.x, it.y, it.width, it.height, it.radius) }.toFloatArray()

/** 표지가 없거나 읽지 못하면 한 점짜리 바탕색을 깐다. 표지가 없어도 이펙트는 그린다. */
private fun decodeCover(path: String?): RainCover {
    val bitmap = path?.let(::decodeBounded)
    if (bitmap == null) {
        val pixel = ByteBuffer.allocateDirect(4).order(ByteOrder.BIG_ENDIAN)
        val argb = artworkBackdropFallback[1].toArgb()
        pixel.put((argb shr 16).toByte()).put((argb shr 8).toByte()).put(argb.toByte()).put(0xFF.toByte())
        pixel.rewind()
        return RainCover(pixel, 1, 1)
    }
    val buffer = ByteBuffer.allocateDirect(bitmap.byteCount)
    bitmap.copyPixelsToBuffer(buffer)
    buffer.rewind()
    return RainCover(buffer, bitmap.width, bitmap.height).also { bitmap.recycle() }
}

private fun decodeBounded(path: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > ThumbnailEditDocument.MAX_SIDE_PX) sample *= 2
    // ARGB_8888 은 메모리에 R, G, B, A 바이트 순서로 놓여 렌더러가 받는 RGBA 와 같다.
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeFile(path, options)
}
