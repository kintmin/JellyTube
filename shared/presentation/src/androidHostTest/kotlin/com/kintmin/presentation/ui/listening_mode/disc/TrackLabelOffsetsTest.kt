package com.kintmin.presentation.ui.listening_mode.disc

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackLabelOffsetsTest {

    private val gaps = listOf(16f, 24f)

    @Test
    fun `판 높이가 달라도 판 사이 틈은 정해 준 값이다`() {
        val heights = mapOf(-2 to 30, -1 to 30, 0 to 60, 1 to 40, 2 to 30)
        val offsets = trackLabelCenterOffsets(heights, gaps)

        fun top(k: Int) = offsets.getValue(k) - heights.getValue(k) / 2f
        fun bottom(k: Int) = offsets.getValue(k) + heights.getValue(k) / 2f
        assertEquals(16f, top(1) - bottom(0), 0.001f)
        assertEquals(24f, top(2) - bottom(1), 0.001f)
        assertEquals(16f, top(0) - bottom(-1), 0.001f)
        assertEquals(24f, top(-1) - bottom(-2), 0.001f)
    }

    @Test
    fun `목록 끝이라 없는 곡은 건너뛴다`() {
        val offsets = trackLabelCenterOffsets(mapOf(-1 to 30, 0 to 60), gaps)
        assertEquals(setOf(-1, 0), offsets.keys)
    }
}
