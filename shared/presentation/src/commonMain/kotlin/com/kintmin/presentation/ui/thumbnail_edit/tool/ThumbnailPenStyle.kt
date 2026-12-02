package com.kintmin.presentation.ui.thumbnail_edit.tool

import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke

/** 펜으로 그을 선의 모양. 캔버스가 아니라 도구에 붙는 값이라 문서에는 들어가지 않는다. */
data class ThumbnailPenStyle(
    val widthPx: Float = DEFAULT_WIDTH_PX,
    val colorArgb: Int = DEFAULT_COLOR_ARGB,
    val opacity: Float = 1f,
) {

    companion object {

        const val DEFAULT_WIDTH_PX = 8f

        /** 바탕이 검정이라 흰색으로 시작한다. */
        const val DEFAULT_COLOR_ARGB: Int = 0xFFFFFFFF.toInt()

        val WIDTH_RANGE = ThumbnailStroke.MIN_WIDTH_PX..64f
    }
}
