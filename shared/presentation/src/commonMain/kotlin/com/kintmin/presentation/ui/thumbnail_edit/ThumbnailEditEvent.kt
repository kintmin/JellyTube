package com.kintmin.presentation.ui.thumbnail_edit

sealed interface ThumbnailEditEvent {

    data class ShowToast(val message: String) : ThumbnailEditEvent

    data object NavigateToBack : ThumbnailEditEvent

    data object OpenImagePicker : ThumbnailEditEvent
}
