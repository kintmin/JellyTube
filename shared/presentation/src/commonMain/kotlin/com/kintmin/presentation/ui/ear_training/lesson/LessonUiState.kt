package com.kintmin.presentation.ui.ear_training.lesson

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress

/**
 * [progress] 는 아직 통과하지 않았으면 null 이다. [playingSound] 는 울리고 있는 소리가 이 과의 소리 가운데 몇 번째인지이고,
 * [soundingKey] 는 울리고 있는 건반이다.
 */
data class LessonUiState(
    val lesson: EarLesson,
    val progress: LessonProgress? = null,
    val playingSound: Int? = null,
    val soundingKey: Int? = null,
)
