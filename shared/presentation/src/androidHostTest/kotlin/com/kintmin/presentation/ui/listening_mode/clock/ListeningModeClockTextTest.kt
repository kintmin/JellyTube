package com.kintmin.presentation.ui.listening_mode.clock

import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningModeClockTextTest {

    @Test
    fun `24시간제로 두 자리씩 쓴다`() {
        assertEquals("07:05", clockText(7, 5))
        assertEquals("23:59", clockText(23, 59))
        assertEquals("00:00", clockText(0, 0))
    }
}
