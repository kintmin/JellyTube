package com.kintmin.domain.ear_training.model

/** 한 주 동안 답한 것. [weeksAgo] 가 0 이면 이번 주다. */
data class WeeklyAnswers(
    val weeksAgo: Int,
    val answerCount: Int,
    val correctCount: Int,
)
