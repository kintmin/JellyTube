package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection

/**
 * 화면에 보이는 그림의 픽셀을 읽는 곳. 합성한 한 장을 새로 굽지 않고 구워 둔 두 장에서 한 점만
 * 불투명한 1×1 에 화면과 같은 방법으로 겹쳐 읽는다. 결과가 불투명이라 플랫폼마다 다른 알파 표현이
 * 끼어들지 않는다.
 */
@Stable
class ThumbnailPixelSource {

    var base: ImageBitmap? by mutableStateOf(null)
        private set

    var pen: ImageBitmap? by mutableStateOf(null)
        private set

    fun update(base: ImageBitmap, pen: ImageBitmap?) {
        this.base = base
        this.pen = pen
    }

    /** [pixel] 의 합성된 색. 그림이 아직 구워지지 않았거나 밖이면 null 이다. */
    fun colorAt(pixel: IntOffset): Int? {
        val base = base ?: return null
        if (pixel.x !in 0 until base.width || pixel.y !in 0 until base.height) return null

        val sample = ImageBitmap(width = 1, height = 1)
        CanvasDrawScope().draw(
            density = Density(density = 1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(sample),
            size = Size(width = 1f, height = 1f),
        ) {
            drawPixel(base, pixel)
            pen?.let { drawPixel(it, pixel) }
        }

        val buffer = IntArray(1)
        sample.readPixels(buffer = buffer, startX = 0, startY = 0, width = 1, height = 1)
        return buffer[0]
    }
}

private fun DrawScope.drawPixel(image: ImageBitmap, pixel: IntOffset) {
    drawImage(
        image = image,
        srcOffset = pixel,
        srcSize = IntSize(width = 1, height = 1),
        dstSize = IntSize(width = 1, height = 1),
        filterQuality = FilterQuality.None,
    )
}
