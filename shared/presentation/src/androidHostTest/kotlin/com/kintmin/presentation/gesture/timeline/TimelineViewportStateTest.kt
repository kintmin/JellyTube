package com.kintmin.presentation.gesture.timeline

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineViewportStateTest {

    @Test
    fun `끄는 사이 내용이 짧아져도 화면은 민 만큼만 움직인다`() {
        val viewport = TimelineViewportState(initialVisibleMs = 30_000, maxVisibleRatio = 1f).apply {
            updateContent(60_000)
            updateWidth(1_000f)
            pan(-1_000f)
        }
        val before = viewport.visibleStartMs
        viewport.updateContent(48_000)

        viewport.pan(10f)

        assertEquals(before - 10f * viewport.msPerPx, viewport.visibleStartMs, 1f)
    }
}
