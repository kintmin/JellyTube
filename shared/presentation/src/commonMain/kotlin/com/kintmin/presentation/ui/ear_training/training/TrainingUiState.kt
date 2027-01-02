package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress

/** [progresses] 는 통과한 과이고, 아직 읽지 못했으면 null 이다. */
data class TrainingUiState(val progresses: Map<EarLesson, LessonProgress>? = null)
