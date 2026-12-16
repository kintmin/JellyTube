package com.kintmin.presentation.platform.image

import android.graphics.Bitmap
import com.kintmin.presentation.platform.image.boxBlur
import com.kintmin.presentation.platform.image.premultiplyArgb
import com.kintmin.presentation.platform.image.unpremultiplyArgb

internal actual fun blurArtworkBitmap(input: Bitmap, radius: Int): Bitmap {
    // HARDWARE 비트맵은 픽셀을 꺼낼 수 없다.
    val source = if (input.config == Bitmap.Config.ARGB_8888) input else input.copy(Bitmap.Config.ARGB_8888, false)
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    // getPixels 와 createBitmap 은 premultiply 하지 않은 색을 주고받는다.
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    val blurred = unpremultiplyArgb(boxBlur(premultiplyArgb(pixels), width, height, radius))
    return Bitmap.createBitmap(blurred, width, height, Bitmap.Config.ARGB_8888)
}
