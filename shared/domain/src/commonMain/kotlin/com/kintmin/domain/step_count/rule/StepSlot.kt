package com.kintmin.domain.step_count.rule

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** 걸음수 차트 한 칸. */
object StepSlot {
    const val MINUTES = 30
    const val MILLIS = MINUTES * 60_000L
    const val PER_DAY = 24 * 60 / MINUTES

    fun indexOf(hour: Int, minute: Int): Int = (hour * 60 + minute) / MINUTES

    /** [millis] 가 속한 칸의 시작 시각. 칸은 [timeZone] 의 벽시계로 나눈다. */
    fun startMillisOf(millis: Long, timeZone: TimeZone): Long {
        val ldt = Instant.fromEpochMilliseconds(millis).toLocalDateTime(timeZone)
        val startMinute = (ldt.minute / MINUTES) * MINUTES
        return LocalDateTime(ldt.year, ldt.month, ldt.day, ldt.hour, startMinute, 0, 0)
            .toInstant(timeZone)
            .toEpochMilliseconds()
    }
}
