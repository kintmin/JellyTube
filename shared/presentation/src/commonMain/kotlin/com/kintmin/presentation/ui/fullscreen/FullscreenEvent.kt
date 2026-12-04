package com.kintmin.presentation.ui.fullscreen

sealed interface FullscreenEvent {
    data class ShowToast(val message: String) : FullscreenEvent
}
