package com.kintmin.presentation.ui.ear_training.custom_practice_edit

sealed interface CustomPracticeEditEvent {

    data object NavigateToBack : CustomPracticeEditEvent

    data class ShowToast(val message: String) : CustomPracticeEditEvent
}
