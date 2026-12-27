package com.kintmin.domain.ear_training.model

/**
 * 서로 헷갈린 두 소리. [lesson] 은 마지막으로 헷갈린 과이고 [choices] 는 그 과가 놓는 차례의 두 이름이다. [missCounts] 는 들은
 * 소리마다 다른 쪽을 고른 횟수이고, [solvedDayCount] 는 그 뒤로 이 짝을 맞힌 날의 수다.
 */
data class ConfusedPair(
    val lesson: EarLesson,
    val choices: List<String>,
    val missCounts: Map<String, Int>,
    val solvedDayCount: Int,
    val lastMissedAtMillis: Long,
)
