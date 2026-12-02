package com.kintmin.presentation.ui.thumbnail_edit.tool

/**
 * 지금 다루는 레이어. 지우개가 어디를 지울지 이것이 정한다 — 레이어마다 따로 지워야 지운
 * 자리에서 아래 그림이 드러난다.
 */
sealed interface ThumbnailLayerTarget {

    data object Pen : ThumbnailLayerTarget

    data class Image(val index: Int) : ThumbnailLayerTarget
}
