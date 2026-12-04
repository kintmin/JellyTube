package com.kintmin.presentation.ui.listening_mode.effect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningModeGlitchScheduleTest {

    private val hour: List<GlitchBand> = buildList {
        var t = 0.0
        while (t < 3_600.0) {
            val burst = ListeningModeGlitchSchedule.nextBurst(t)
            addAll(burst)
            t = burst.last().let { it.startSeconds + it.durationSeconds }
        }
    }

    @Test
    fun `띠가 바뀌는 것은 어느 1초에도 3번을 넘지 않는다`() {
        val starts = hour.map { it.startSeconds }
        starts.forEach { from ->
            assertTrue(starts.count { it >= from && it < from + 1.0 } <= 3)
        }
    }

    @Test
    fun `덩어리는 화면 가로를 다 덮지 않고 화면 안에 있다`() {
        hour.forEach {
            val g = it.glitch
            assertTrue(g.bottom - g.top <= ListeningModeGlitchSchedule.MAX_BAND_HEIGHT + 1e-6f)
            assertTrue(g.right - g.left <= ListeningModeGlitchSchedule.MAX_BAND_WIDTH + 1e-6f)
            assertTrue(g.top >= 0f && g.bottom <= 1f && g.left >= 0f && g.right <= 1f)
        }
    }

    @Test
    fun `띠끼리 겹치지 않고 시간 순서대로 온다`() {
        hour.zipWithNext().forEach { (a, b) -> assertTrue(a.startSeconds + a.durationSeconds <= b.startSeconds) }
    }

    @Test
    fun `같은 시각에는 늘 같은 띠다`() {
        assertEquals(ListeningModeGlitchSchedule.nextBurst(123.4), ListeningModeGlitchSchedule.nextBurst(123.4))
    }

    @Test
    fun `몇 초에 한 번씩 터진다`() {
        val bursts = hour.map { it.startSeconds }.size
        assertTrue("한 시간에 $bursts 번", bursts in 1_200..3_000)
    }
}
