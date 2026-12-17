package com.kintmin.presentation.platform.image

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Surface
import platform.Foundation.NSData
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

actual suspend fun decodeThumbnailImage(imageFileFullPath: String, maxSidePx: Int): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val data = NSData.dataWithContentsOfFile(imageFileFullPath) ?: return@runCatching null
            data.toByteArray().toThumbnailImageBitmap(maxSidePx)
        }.getOrNull()
    }

actual suspend fun decodeThumbnailImageBytes(imageData: ByteArray, maxSidePx: Int): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching { imageData.toThumbnailImageBitmap(maxSidePx) }.getOrNull()
    }

actual suspend fun encodeThumbnailImage(bitmap: ImageBitmap, lossless: Boolean): EncodedThumbnailImage? =
    withContext(Dispatchers.IO) {
        runCatching {
            // 이 플랫폼의 인코더는 webp 를 쓰지 못한다. 캔버스 바탕이 늘 불투명해 jpg 로 잃을 것이 없다.
            val format = if (lossless) EncodedImageFormat.PNG else EncodedImageFormat.JPEG
            val data = Image.makeFromBitmap(bitmap.asSkiaBitmap())
                .encodeToData(format, THUMBNAIL_IMAGE_QUALITY)
                ?: error("그림을 담을 수 없습니다.")
            EncodedThumbnailImage(bytes = data.bytes, ext = if (lossless) "png" else "jpg")
        }.getOrNull()
    }

/** 긴 변이 [maxSidePx] 를 넘으면 줄여서 올린다. 그대로 들고 있으면 레이어 다섯 장에서 메모리가 터진다. */
private fun ByteArray.toThumbnailImageBitmap(maxSidePx: Int): ImageBitmap {
    val image = Image.makeFromEncoded(this)

    val longSide = maxOf(image.width, image.height)
    if (longSide <= maxSidePx) return image.toComposeImageBitmap()

    val scale = maxSidePx.toFloat() / longSide
    val width = (image.width * scale).toInt().coerceAtLeast(1)
    val height = (image.height * scale).toInt().coerceAtLeast(1)
    val surface = Surface.makeRaster(
        ImageInfo(
            width = width,
            height = height,
            colorType = ColorType.N32,
            alphaType = ColorAlphaType.PREMUL,
        )
    )
    surface.canvas.scale(scale, scale)
    surface.canvas.drawImage(image, 0f, 0f)
    return surface.makeImageSnapshot().toComposeImageBitmap()
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray = ByteArray(length.toInt()).apply {
    if (isNotEmpty()) usePinned { memcpy(it.addressOf(0), bytes, length) }
}
