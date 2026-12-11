package com.kintmin.presentation.extension

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DurationExtensionTest {

    @Test
    fun `시간과 분으로 적고 초는 버린다`() {
        assertEquals("4시간 38분", (4.hours + 38.minutes + 30.seconds).toHourMinuteText())
        assertEquals("38분", (38.minutes + 59.seconds).toHourMinuteText())
    }

    @Test
    fun `딱 떨어지는 시간은 분을 붙이지 않는다`() {
        assertEquals("2시간", (2.hours + 20.seconds).toHourMinuteText())
    }

    @Test
    fun `1분이 안 되면 미만으로 적는다`() {
        assertEquals("1분 미만", 0.seconds.toHourMinuteText())
        assertEquals("1분 미만", 59.seconds.toHourMinuteText())
    }
}
