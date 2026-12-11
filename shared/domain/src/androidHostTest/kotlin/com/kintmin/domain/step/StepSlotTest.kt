package com.kintmin.domain.step

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test

class StepSlotTest {

    private fun millis(hour: Int, minute: Int, timeZone: TimeZone): Long =
        LocalDateTime(2026, 12, 9, hour, minute).toInstant(timeZone).toEpochMilliseconds()

    @Test
    fun `칸 시작은 그 지역 시각의 30분 단위로 내린다`() {
        val seoul = TimeZone.of("Asia/Seoul")

        assertEquals(millis(2, 30, seoul), StepSlot.startMillisOf(millis(2, 47, seoul), seoul))
    }

    @Test
    fun `UTC 와 45분 차이 나는 지역도 그 지역 시각으로 내린다`() {
        val kathmandu = TimeZone.of("Asia/Kathmandu")

        assertEquals(millis(2, 30, kathmandu), StepSlot.startMillisOf(millis(2, 47, kathmandu), kathmandu))
    }
}
