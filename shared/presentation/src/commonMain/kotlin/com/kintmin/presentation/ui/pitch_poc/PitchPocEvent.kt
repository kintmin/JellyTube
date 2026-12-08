package com.kintmin.presentation.ui.pitch_poc

sealed interface PitchPocEvent {
    data class ShowToast(val message: String) : PitchPocEvent
}
