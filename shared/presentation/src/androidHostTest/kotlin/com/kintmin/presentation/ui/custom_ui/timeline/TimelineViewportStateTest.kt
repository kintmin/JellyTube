package com.kintmin.presentation.ui.custom_ui.timeline

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineViewportStateTest {

    @Test
    fun `최소 확대 길이보다 짧은 곡도 첫 화면을 맞춘다`() {
        val viewport = TimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)

        viewport.updateWidth(1_000f)
        viewport.updateContent(500)

        assertEquals(1_000f, viewport.visibleEndMs - viewport.visibleStartMs)
    }

    @Test
    fun `첫 화면 길이는 곡 길이를 넘지 않는다`() {
        val viewport = TimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)

        viewport.updateWidth(1_000f)
        viewport.updateContent(5_000)

        assertEquals(5_000f, viewport.visibleEndMs - viewport.visibleStartMs)
    }
}
