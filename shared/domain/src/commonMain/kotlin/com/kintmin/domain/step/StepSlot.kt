package com.kintmin.domain.step

import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** 걸음수 차트 한 칸. */
object StepSlot {
    const val MINUTES = 30
    const val MILLIS = MINUTES * 60_000L
    const val PER_DAY = 24 * 60 / MINUTES

    fun indexOf(hour: Int, minute: Int): Int = (hour * 60 + minute) / MINUTES

    fun startMillisOf(millis: Long, timeZone: TimeZone): Long {
        val ldt = Instant.fromEpochMilliseconds(millis).toLocalDateTime(timeZone)
        val minuteOfDay = indexOf(ldt.hour, ldt.minute) * MINUTES
        return ldt.date.atTime(minuteOfDay / 60, minuteOfDay % 60).toInstant(timeZone).toEpochMilliseconds()
    }
}
