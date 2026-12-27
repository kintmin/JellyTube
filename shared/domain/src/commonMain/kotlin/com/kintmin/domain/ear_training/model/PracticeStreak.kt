package com.kintmin.domain.ear_training.model

/** 이어서 연습한 날. 어제까지 이어 왔으면 오늘 아직 연습하지 않았어도([isTodayDone]) [days] 는 끊기지 않는다. */
data class PracticeStreak(val days: Int, val longestDays: Int, val isTodayDone: Boolean)
