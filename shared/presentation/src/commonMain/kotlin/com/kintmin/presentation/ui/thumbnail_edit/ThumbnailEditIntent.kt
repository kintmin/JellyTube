package com.kintmin.presentation.ui.thumbnail_edit

sealed interface ThumbnailEditIntent {

    data object OnClickSave : ThumbnailEditIntent

    data class OnToggleCropMode(val enabled: Boolean) : ThumbnailEditIntent

    /** 자르는 틀에서 손을 뗐을 때. 끄는 동안이 아니라 이때 한 번만 문서가 바뀐다. */
    data class OnCropped(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) : ThumbnailEditIntent
}
