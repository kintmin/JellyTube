package com.kintmin.domain.step.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LastStepSensorTest {

    @Test
    fun `읽은 시각보다 뒤의 기록이 있으면 낡았다`() {
        val last = LastStepSensor(74060L, 1_000L, "A")

        assertTrue(last.isBehind(listOf(StepData(900L, 74050L), StepData(1_001L, 0L))))
    }

    @Test
    fun `읽은 시각까지의 기록만 있으면 낡지 않았다`() {
        val last = LastStepSensor(1150L, 1_000L, "A")

        assertFalse(last.isBehind(listOf(StepData(900L, 1120L), StepData(1_000L, 1150L))))
    }

    @Test
    fun `시각이 없는 값은 낡았다고 보지 않는다`() {
        val last = LastStepSensor(74060L, null, null)

        assertFalse(last.isBehind(listOf(StepData(10_000L, 0L))))
    }
}
