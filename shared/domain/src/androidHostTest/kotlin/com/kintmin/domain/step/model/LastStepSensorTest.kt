package com.kintmin.domain.step.model

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LastStepSensorTest {

    private val seoul = TimeZone.of("Asia/Seoul")

    private fun millis(hour: Int, minute: Int): Long =
        LocalDateTime(2026, 12, 9, hour, minute).toInstant(seoul).toEpochMilliseconds()

    @Test
    fun `더 늦은 칸의 기록이 있으면 낡았다`() {
        val last = LastStepSensor(74060L, millis(2, 30), "A")

        assertTrue(last.isBehind(listOf(StepData(millis(2, 0), 74050L), StepData(millis(3, 0), 74060L)), seoul))
    }

    @Test
    fun `같은 칸의 기록까지만 있으면 낡지 않았다`() {
        val last = LastStepSensor(1150L, millis(9, 30), "A")

        assertFalse(last.isBehind(listOf(StepData(millis(9, 30), 1120L), StepData(millis(9, 40), 1150L)), seoul))
    }

    @Test
    fun `칸이 없는 값은 낡았다고 보지 않는다`() {
        val last = LastStepSensor(74060L, null, null)

        assertFalse(last.isBehind(listOf(StepData(millis(10, 3), 0L)), seoul))
    }
}
