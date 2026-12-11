package com.kintmin.domain.step

import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.time.Instant

/** 걸음수 차트 한 칸. */
object StepSlot {
    const val MINUTES = 30
    const val MILLIS = MINUTES * 60_000L
    const val PER_DAY = 24 * 60 / MINUTES

    fun indexOf(hour: Int, minute: Int): Int = (hour * 60 + minute) / MINUTES

    /** 그 순간의 오프셋으로 내린다. 지역 시각을 되돌려 계산하면 서머타임이 끝나는 겹친 한 시간에서 앞 오프셋이 골라진다. */
    fun startMillisOf(millis: Long, timeZone: TimeZone): Long {
        val offsetMillis = timeZone.offsetAt(Instant.fromEpochMilliseconds(millis)).totalSeconds * 1000L
        val localMillis = millis + offsetMillis
        return localMillis - localMillis.mod(MILLIS) - offsetMillis
    }
}
