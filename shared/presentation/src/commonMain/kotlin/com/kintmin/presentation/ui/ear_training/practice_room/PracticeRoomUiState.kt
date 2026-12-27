package com.kintmin.presentation.ui.ear_training.practice_room

import com.kintmin.domain.ear_training.model.CustomPractice

/** [practices] 가 null 이면 아직 읽지 못한 것이다. [examBests] 는 단계마다 듣고 고르기 시험에서 받은 가장 높은 점수다. */
data class PracticeRoomUiState(
    val practices: List<CustomPractice>? = null,
    val examBests: Map<Int, Int> = emptyMap(),
    val practiceToDelete: CustomPractice? = null,
)
