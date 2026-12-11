package com.kintmin.presentation.extension

import kotlin.time.Duration

fun Duration.to_hh_colon_mm_colon_ss() = toComponents { hours, minutes, seconds, _ ->
    if (hours != 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:${
            seconds.toString().padStart(2, '0')
        }"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

fun Duration.to_hh_colon_mm_colon_ss_dot_sss() = toComponents { hours, minutes, seconds, nanoseconds ->
    val milliseconds = (nanoseconds / 1_000_000).toString().padStart(3, '0')
    if (hours != 0L) {
        "$hours:${minutes.toString().padStart(2, '0')}:${
            seconds.toString().padStart(2, '0')
        }.$milliseconds"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}.$milliseconds"
    }
}

/** "4시간 38분" 형태. 초는 버린다. */
fun Duration.toHourMinuteText(): String = toComponents { hours, minutes, _, _ ->
    when {
        hours == 0L && minutes == 0 -> "1분 미만"
        hours == 0L -> "${minutes}분"
        minutes == 0 -> "${hours}시간"
        else -> "${hours}시간 ${minutes}분"
    }
}
