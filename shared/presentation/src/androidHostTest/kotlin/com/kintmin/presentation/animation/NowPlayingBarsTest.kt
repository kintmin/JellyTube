package com.kintmin.presentation.animation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingBarsTest {

    @Test
    fun `위상 0 은 가장 낮고 절반은 꽉 찬다`() {
        assertEquals(0.3f, barLevelAt(0f), TOLERANCE)
        assertEquals(1f, barLevelAt(0.5f), TOLERANCE)
    }

    @Test
    fun `오르내림 한 번을 돌면 제자리로 온다`() {
        assertEquals(0.2f, advanceBarPhase(0.2f, 1200L, 600), TOLERANCE)
        assertEquals(0.2f, advanceBarPhase(0.2f, 900L, 450), TOLERANCE)
    }

    @Test
    fun `올라가는 데 걸리는 시간은 주기 그대로다`() {
        assertEquals(1f, barLevelAt(advanceBarPhase(0f, 600L, 600)), TOLERANCE)
        assertEquals(0.3f, barLevelAt(advanceBarPhase(0f, 1200L, 600)), TOLERANCE)
    }

    @Test
    fun `오래 돌려도 높이가 한쪽으로 흐르지 않는다`() {
        var phase = 0.1f
        val levels = mutableListOf<Float>()
        repeat(FRAME_COUNT) {
            phase = advanceBarPhase(phase, FRAME_MILLIS, 600)
            levels += barLevelAt(phase)
        }

        assertTrue(levels.all { it in 0.3f..1f })
        assertTrue(levels.max() > 0.95f)
        assertTrue(levels.min() < 0.35f)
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
