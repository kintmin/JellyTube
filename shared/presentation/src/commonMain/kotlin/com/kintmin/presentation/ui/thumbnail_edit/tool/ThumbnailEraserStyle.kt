package com.kintmin.presentation.ui.thumbnail_edit.tool

import com.kintmin.domain.thumbnail_edit.model.ThumbnailStroke

/** 지우개의 크기. 1px 까지 줄일 수 있고, 그때는 한 칸씩만 지워진다. */
data class ThumbnailEraserStyle(
    val widthPx: Float = DEFAULT_WIDTH_PX,
) {

    companion object {

        const val DEFAULT_WIDTH_PX = 24f

        val WIDTH_RANGE = ThumbnailStroke.MIN_WIDTH_PX..128f
    }
}
