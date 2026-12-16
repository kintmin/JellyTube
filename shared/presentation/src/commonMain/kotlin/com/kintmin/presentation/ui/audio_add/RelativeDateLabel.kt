package com.kintmin.presentation.ui.audio_add

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number

fun relativeDateLabel(date: LocalDate, today: LocalDate): String {
    val days = date.daysUntil(today)
    return when {
        days <= 0 -> "오늘"
        days == 1 -> "어제"
        days < 7 -> "${days}일 전"
        days < 28 -> "${days / 7}주 전"
        date.year == today.year -> "${date.month.number}월 ${date.day}일"
        else -> "${date.year}년 ${date.month.number}월 ${date.day}일"
    }
}
