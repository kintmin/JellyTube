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

    @Test
    fun `서머타임이 끝나 겹친 시각은 그 순간의 오프셋으로 내린다`() {
        val newYork = TimeZone.of("America/New_York")
        // 2024-11-03 두 번째 01:40(EST, UTC-5) = 06:40Z. 칸 시작은 두 번째 01:30 = 06:30Z 다.
        val secondOneForty = LocalDateTime(2024, 11, 3, 6, 40).toInstant(TimeZone.UTC).toEpochMilliseconds()
        val secondOneThirty = LocalDateTime(2024, 11, 3, 6, 30).toInstant(TimeZone.UTC).toEpochMilliseconds()

        assertEquals(secondOneThirty, StepSlot.startMillisOf(secondOneForty, newYork))
    }
}
