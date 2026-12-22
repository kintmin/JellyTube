package com.kintmin.presentation.ui.audio_add.melody_shelf

sealed interface MelodyShelfEvent {
    data class NavigateToMelodyEdit(val projectId: Int) : MelodyShelfEvent
    data class ShowToast(val message: String) : MelodyShelfEvent
}
