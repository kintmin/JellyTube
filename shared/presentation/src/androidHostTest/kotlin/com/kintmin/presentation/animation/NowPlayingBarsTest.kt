package com.kintmin.presentation.animation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingBarsTest {

    @Test
    fun `오래 돌려도 높이가 한쪽으로 흐르지 않는다`() {
        var phase = 0.1f
        val levels = mutableListOf<Float>()
        repeat(FRAME_COUNT) {
            phase = advanceBarPhase(phase, FRAME_MILLIS, 600)
            levels += barLevelAt(phase)
        }

        val lowest = barLevelAt(0f)
        val highest = barLevelAt(0.5f)
        val margin = (highest - lowest) * 0.1f
        assertTrue(levels.all { it in lowest..highest })
        assertTrue(levels.max() > highest - margin)
        assertTrue(levels.min() < lowest + margin)
    }

    @Test
    fun `멈춘 위상에서 이어 돌린 높이는 끊기지 않는다`() {
        val paused = 0.42f
        val resumed = advanceBarPhase(paused, FRAME_MILLIS, 600)

        assertEquals(barLevelAt(paused), barLevelAt(resumed), 0.05f)
    }

    private companion object {
        const val TOLERANCE = 1e-4f
        const val FRAME_MILLIS = 16L
        const val FRAME_COUNT = 1000
    }
}
