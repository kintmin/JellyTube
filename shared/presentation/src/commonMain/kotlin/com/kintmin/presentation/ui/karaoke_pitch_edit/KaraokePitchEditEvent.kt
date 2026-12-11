package com.kintmin.presentation.ui.karaoke_pitch_edit

sealed interface KaraokePitchEditEvent {
    data object NavigateToBack : KaraokePitchEditEvent
    data class ShowToast(val message: String) : KaraokePitchEditEvent
}
