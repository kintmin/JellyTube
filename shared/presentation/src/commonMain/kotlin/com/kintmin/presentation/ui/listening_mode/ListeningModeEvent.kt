package com.kintmin.presentation.ui.listening_mode

sealed interface ListeningModeEvent {
    data class ShowToast(val message: String) : ListeningModeEvent
}
