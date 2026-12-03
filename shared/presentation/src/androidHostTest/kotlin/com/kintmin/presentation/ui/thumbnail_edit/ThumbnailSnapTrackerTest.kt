package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailSnapTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailSnapTrackerTest {

    private val tracker = ThumbnailSnapTracker()
    private val targets = listOf(100f, 300f)

    private fun snap(value: Float) =
        tracker.apply(value = value, targets = targets, enterDistance = 5f, exitDistance = 10f)

    @Test
    fun `붙는 거리 안으로 들어오면 대상 값이 된다`() {
        assertEquals(100f, snap(103f), 0f)
        assertTrue(tracker.isSnapped)
    }

    @Test
    fun `붙는 거리 밖이면 그대로 둔다`() {
        assertEquals(110f, snap(110f), 0f)
        assertFalse(tracker.isSnapped)
    }

    @Test
    fun `붙은 뒤에는 떨어지는 거리까지 버틴다`() {
        snap(103f)

        // 붙는 거리(5)보다 멀지만 떨어지는 거리(10) 안이라 아직 붙어 있다
        assertEquals(100f, snap(108f), 0f)
        assertTrue(tracker.isSnapped)
    }

    @Test
    fun `떨어지는 거리를 넘기면 풀린다`() {
        snap(103f)

        assertEquals(115f, snap(115f), 0f)
        assertFalse(tracker.isSnapped)
    }

    @Test
    fun `여러 대상 중 가장 가까운 것에 붙는다`() {
        assertEquals(300f, snap(298f), 0f)
    }

    @Test
    fun `대상이 없으면 아무것도 하지 않는다`() {
        val value = tracker.apply(value = 42f, targets = emptyList(), enterDistance = 5f, exitDistance = 10f)

        assertEquals(42f, value, 0f)
        assertFalse(tracker.isSnapped)
    }

    @Test
    fun `되돌리면 붙어 있던 것을 잊는다`() {
        snap(103f)
        tracker.reset()

        assertFalse(tracker.isSnapped)
        assertEquals(108f, snap(108f), 0f)
    }
}
