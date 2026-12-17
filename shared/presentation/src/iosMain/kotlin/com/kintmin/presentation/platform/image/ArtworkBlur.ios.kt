package com.kintmin.presentation.platform.image

import com.kintmin.presentation.platform.image.boxBlur
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo

internal actual fun blurArtworkBitmap(input: Bitmap, radius: Int): Bitmap {
    val width = input.width
    val height = input.height
    val info = ImageInfo(width, height, ColorType.RGBA_8888, ColorAlphaType.PREMUL)
    val bytes = input.readPixels(info, width * BYTES_PER_PIXEL, 0, 0) ?: return input

    val packed = IntArray(width * height) { i ->
        val at = i * BYTES_PER_PIXEL
        (bytes[at].toInt() and 0xFF) or
            ((bytes[at + 1].toInt() and 0xFF) shl 8) or
            ((bytes[at + 2].toInt() and 0xFF) shl 16) or
            ((bytes[at + 3].toInt() and 0xFF) shl 24)
    }
    val blurred = boxBlur(packed, width, height, radius)
    val out = ByteArray(bytes.size)
    for (i in blurred.indices) {
        for (c in 0 until BYTES_PER_PIXEL) out[i * BYTES_PER_PIXEL + c] = (blurred[i] ushr (c * 8)).toByte()
    }

    return Bitmap().apply {
        allocPixels(info)
        installPixels(info, out, width * BYTES_PER_PIXEL)
    }
}

private const val BYTES_PER_PIXEL = 4
