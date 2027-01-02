package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress

/**
 * [progresses] 는 통과한 과이고, 아직 읽지 못했으면 null 이다. [examBests] 는 수준마다 시험에서 받은 가장 높은 점수이고, 보지 않은
 * 것은 없다.
 */
data class TrainingUiState(
    val progresses: Map<EarLesson, LessonProgress>? = null,
    val examBests: Map<Int, Int> = emptyMap(),
    val customPracticeCount: Int = 0,
)
