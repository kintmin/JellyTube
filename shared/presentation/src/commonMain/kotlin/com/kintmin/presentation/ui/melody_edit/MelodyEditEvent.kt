package com.kintmin.presentation.ui.melody_edit

sealed interface MelodyEditEvent {
    data class ShowToast(val message: String) : MelodyEditEvent
    data object LaunchAudioFilePicker : MelodyEditEvent
    data object NavigateToBack : MelodyEditEvent
}
