package com.kintmin.domain.ear_training.model

/** 한 판에서 답한 것을 모은 것. [lesson] 은 그 판에서 답한 과 가운데 하나이고, 직접 만든 연습에는 없다. */
data class AnsweredSession(
    val startedAtMillis: Long,
    val mode: EarTrainingMode,
    val lesson: EarLesson?,
    val questionCount: Int,
    val correctCount: Int,
)
