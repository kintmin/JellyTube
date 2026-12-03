package com.kintmin.presentation.ui.thumbnail_edit

import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailSnapTracker
import com.kintmin.presentation.ui.thumbnail_edit.tool.snapRotation
import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailRotationSnapTest {

    private val tracker = ThumbnailSnapTracker()

    @Test
    fun `직각 가까이 끌면 직각에 붙는다`() {
        assertEquals(90f, tracker.snapRotation(85f), 0f)
    }

    @Test
    fun `바로 세운 자리와 뒤집은 자리에도 붙는다`() {
        assertEquals(0f, tracker.snapRotation(3f), 0f)
        assertEquals(-180f, ThumbnailSnapTracker().snapRotation(-176f), 0f)
        assertEquals(180f, ThumbnailSnapTracker().snapRotation(175f), 0f)
    }

    @Test
    fun `멈출 자리에서 멀면 그대로 둔다`() {
        assertEquals(45f, tracker.snapRotation(45f), 0f)
        assertEquals(100f, ThumbnailSnapTracker().snapRotation(100f), 0f)
    }

    @Test
    fun `붙은 뒤에는 더 멀리 끌어야 떨어진다`() {
        assertEquals(90f, tracker.snapRotation(85f), 0f)

        // 붙기 전이라면 지나쳤을 거리인데도 붙어 있다
        assertEquals(90f, tracker.snapRotation(100f), 0f)
        assertEquals(105f, tracker.snapRotation(105f), 0f)
    }
}
