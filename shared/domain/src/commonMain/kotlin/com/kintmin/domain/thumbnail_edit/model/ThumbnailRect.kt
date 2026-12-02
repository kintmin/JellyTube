package com.kintmin.domain.thumbnail_edit.model

/**
 * 네 변의 자리. **쓰는 곳마다 단위가 다르다** — 캔버스 배치는 픽셀이고, 원본에서 떼어 올 구간은
 * 0~1 비율이다. 구간을 비율로 두면 같은 그림을 다른 크기로 다시 받아도 같은 데를 가리킨다.
 */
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

    companion object {

        /** 원본 전체를 쓴다는 뜻의 비율 구간. */
        val FULL = ThumbnailRect(left = 0f, top = 0f, right = 1f, bottom = 1f)
    }
}
