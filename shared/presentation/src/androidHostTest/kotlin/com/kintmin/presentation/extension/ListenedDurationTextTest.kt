package com.kintmin.presentation.extension

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ListenedDurationTextTest {

    @Test
    fun `들은 시간은 시간과 분으로 적는다`() {
        assertEquals("0분", Duration.ZERO.toListenedText())
        assertEquals("1분 미만", 30.seconds.toListenedText())
        assertEquals("42분", (42.minutes + 59.seconds).toListenedText())
        assertEquals("1시간 0분", 1.hours.toListenedText())
        assertEquals("312시간 20분", (312.hours + 20.minutes).toListenedText())
    }
}
