package com.kintmin.presentation.platform

import android.graphics.Bitmap
import com.kintmin.presentation.ui.common.boxBlur

internal actual fun blurArtworkBitmap(input: Bitmap, radius: Int): Bitmap {
    // HARDWARE 비트맵은 픽셀을 꺼낼 수 없다.
    val source = if (input.config == Bitmap.Config.ARGB_8888) input else input.copy(Bitmap.Config.ARGB_8888, false)
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    return Bitmap.createBitmap(boxBlur(pixels, width, height, radius), width, height, Bitmap.Config.ARGB_8888)
}
