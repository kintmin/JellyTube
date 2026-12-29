package com.kintmin.presentation.ui.music_making

sealed interface MelodyProjectsEvent {
    data class NavigateToMelodyEdit(val projectId: Int) : MelodyProjectsEvent
    data object ShowUnreadableDialog : MelodyProjectsEvent
    data class ShowToast(val message: String) : MelodyProjectsEvent
}
