package com.kintmin.presentation.ui.ear_training.custom_practice_list

sealed interface CustomPracticeListEvent {

    data class ShowToast(val message: String) : CustomPracticeListEvent
}
