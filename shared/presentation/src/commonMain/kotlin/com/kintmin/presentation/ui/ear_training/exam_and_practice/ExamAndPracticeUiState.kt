package com.kintmin.presentation.ui.ear_training.exam_and_practice

import com.kintmin.domain.ear_training.model.CustomPractice

/** [practices] 가 null 이면 아직 읽지 못한 것이다. [examBests] 는 수준마다 시험에서 받은 가장 높은 점수이고, 보지 않은 것은 없다. */
data class ExamAndPracticeUiState(
    val practices: List<CustomPractice>? = null,
    val examBests: Map<Int, Int> = emptyMap(),
    val practiceToDelete: CustomPractice? = null,
)
