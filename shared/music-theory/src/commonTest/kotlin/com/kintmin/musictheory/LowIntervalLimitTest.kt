package com.kintmin.musictheory

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LowIntervalLimitTest {

    private val lowC = 36
    private val middleC = 60

    @Test
    fun `낮은 데서는 3도가 뭉개지고 5도와 옥타브는 맑다`() {
        assertTrue(isMuddy(lowC, lowC + 3) && isMuddy(lowC, lowC + 4))
        assertFalse(isMuddy(lowC, lowC + 7) || isMuddy(lowC, lowC + 12))
    }

    @Test
    fun `가온다부터는 어떤 음정도 뭉개지지 않는다`() {
        (1..24).forEach { distance -> assertFalse(isMuddy(middleC, middleC + distance), "$distance") }
    }
}
