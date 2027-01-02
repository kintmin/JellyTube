package com.kintmin.presentation.ui.ear_training.custom_practice_list

import com.kintmin.domain.ear_training.model.CustomPractice

sealed interface CustomPracticeListIntent {

    data class OnClickDelete(val practice: CustomPractice) : CustomPracticeListIntent

    data object OnConfirmDelete : CustomPracticeListIntent

    data object OnDismissDeleteDialog : CustomPracticeListIntent
}
