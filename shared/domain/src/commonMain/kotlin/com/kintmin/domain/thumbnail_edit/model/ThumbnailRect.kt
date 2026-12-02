package com.kintmin.domain.thumbnail_edit.model

/** 캔버스 안의 네 변 자리. 픽셀이다. */
data class ThumbnailRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {

    val width: Float get() = right - left

    val height: Float get() = bottom - top

    fun translated(dx: Float, dy: Float) = ThumbnailRect(
        left = left + dx,
        top = top + dy,
        right = right + dx,
        bottom = bottom + dy,
    )
}
