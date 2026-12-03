package com.kintmin.presentation.ui.thumbnail_edit.tool

import androidx.compose.ui.graphics.toArgb
import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke
import com.kintmin.presentation.theme.thumbnailDefaultPenColor

/** 펜으로 그을 선의 모양. 캔버스가 아니라 도구에 붙는 값이라 문서에는 들어가지 않는다. */
data class ThumbnailPenStyle(
    val widthPx: Float = DEFAULT_WIDTH_PX,
    val colorArgb: Int = thumbnailDefaultPenColor.toArgb(),
    val opacity: Float = 1f,
) {

    companion object {

        const val DEFAULT_WIDTH_PX = 8f

        /** 상한은 캔버스 하한(64px)과 같다. 한 획이 캔버스를 통째로 덮는 것까지가 끝이다. */
        val WIDTH_RANGE = ThumbnailStroke.MIN_WIDTH_PX..64f
    }
}
