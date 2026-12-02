package com.kintmin.presentation.ui.thumbnail_edit.tool

import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke

/** 지우개의 크기. 1px 까지 줄일 수 있고, 그때는 한 칸씩만 지워진다. */
data class ThumbnailEraserStyle(
    val widthPx: Float = DEFAULT_WIDTH_PX,
) {

    companion object {

        /** 처음부터 손가락 밖으로 테두리가 보일 만한 크기. 더 작으면 어디를 지우는지 가려진다. */
        const val DEFAULT_WIDTH_PX = 48f

        val WIDTH_RANGE = ThumbnailStroke.MIN_WIDTH_PX..128f
    }
}
