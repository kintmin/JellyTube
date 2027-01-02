package com.kintmin.presentation.ui.ear_training.exam_and_practice

import com.kintmin.domain.ear_training.model.CustomPractice

sealed interface ExamAndPracticeIntent {

    data class OnClickDelete(val practice: CustomPractice) : ExamAndPracticeIntent

    data object OnConfirmDelete : ExamAndPracticeIntent

    data object OnDismissDeleteDialog : ExamAndPracticeIntent
}
