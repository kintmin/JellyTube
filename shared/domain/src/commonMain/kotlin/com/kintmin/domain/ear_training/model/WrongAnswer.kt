package com.kintmin.domain.ear_training.model

/** [answer] 를 듣고 [chosen] 을 고른 것. 이름은 답한 기록의 것 그대로다. */
data class WrongAnswer(
    val answeredAtMillis: Long,
    val mode: EarTrainingMode,
    val lesson: EarLesson,
    val answer: String,
    val chosen: String,
)
