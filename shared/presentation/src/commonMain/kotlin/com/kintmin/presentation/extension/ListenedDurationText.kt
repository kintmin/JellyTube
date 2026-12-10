package com.kintmin.presentation.extension

import kotlin.time.Duration

/** "3시간 5분" · "42분". 1분이 안 되면 "1분 미만", 없으면 "0분". */
fun Duration.toListenedText(): String {
    val hours = inWholeHours
    val minutes = inWholeMinutes % 60
    return when {
        hours > 0 -> "${hours}시간 ${minutes}분"
        minutes > 0 -> "${minutes}분"
        this > Duration.ZERO -> "1분 미만"
        else -> "0분"
    }
}
