package com.kintmin.presentation.ui.ear_training.training_track

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.LessonProgress

/** [progresses] 는 통과한 과이고, 아직 읽지 못했으면 null 이다. */
data class TrainingTrackUiState(val track: EarLessonTrack, val progresses: Map<EarLesson, LessonProgress>? = null)
