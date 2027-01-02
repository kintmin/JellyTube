package com.kintmin.presentation.ui.ear_training.custom_practice_list

import com.kintmin.domain.ear_training.model.CustomPractice

/** [practices] 가 null 이면 아직 읽지 못한 것이다. */
data class CustomPracticeListUiState(
    val practices: List<CustomPractice>? = null,
    val practiceToDelete: CustomPractice? = null,
)
