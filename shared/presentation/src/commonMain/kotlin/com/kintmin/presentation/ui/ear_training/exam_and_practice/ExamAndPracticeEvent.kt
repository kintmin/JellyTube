package com.kintmin.presentation.ui.ear_training.exam_and_practice

sealed interface ExamAndPracticeEvent {

    data class ShowToast(val message: String) : ExamAndPracticeEvent
}
