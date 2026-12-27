package com.kintmin.domain.ear_training.model

/** [answer] 를 듣고 답한 것. [chosenCounts] 는 고른 답마다의 횟수이고 맞힌 것도 든다. */
data class SoundStatistics(
    val answer: String,
    val chosenCounts: Map<String, Int>,
    val medianElapsedMillis: Long,
)
