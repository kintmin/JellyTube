package com.kintmin.presentation.ui.music_making

sealed interface MelodyProjectsEvent {
    data class NavigateToMelodyEdit(val projectId: Int) : MelodyProjectsEvent
    data class ShowToast(val message: String) : MelodyProjectsEvent
}
