package com.kintmin.domain.ear_training.model

/** 소리 하나를 듣고 고른 답. [answer] 와 [chosen] 은 답한 기록의 이름 그대로다. */
data class ChoiceAnswer(
    val answeredAtMillis: Long,
    val kind: SoundKind,
    val answer: String,
    val chosen: String,
    val elapsedMillis: Long,
)
