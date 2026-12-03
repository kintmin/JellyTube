package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import com.kintmin.presentation.ui.thumbnail_edit.canvas.loupeTopLeft
import com.kintmin.presentation.ui.thumbnail_edit.canvas.thumbnailPixelAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailPixelAtTest {

    @Test
    fun `문서 좌표는 내려서 픽셀이 된다`() {
        assertEquals(IntOffset(3, 4), thumbnailPixelAt(Offset(3.9f, 4.1f), widthPx = 10, heightPx = 10))
        assertEquals(IntOffset(0, 0), thumbnailPixelAt(Offset(0f, 0f), widthPx = 10, heightPx = 10))
    }

    @Test
    fun `마지막 픽셀은 닿고 그 너머는 밖이다`() {
        assertEquals(IntOffset(9, 9), thumbnailPixelAt(Offset(9.99f, 9.99f), widthPx = 10, heightPx = 10))
        assertNull(thumbnailPixelAt(Offset(10f, 5f), widthPx = 10, heightPx = 10))
        assertNull(thumbnailPixelAt(Offset(5f, 10f), widthPx = 10, heightPx = 10))
    }

    @Test
    fun `음수 좌표는 0 으로 쓸려 들어가지 않고 밖이다`() {
        assertNull(thumbnailPixelAt(Offset(-0.1f, 5f), widthPx = 10, heightPx = 10))
        assertNull(thumbnailPixelAt(Offset(5f, -3f), widthPx = 10, heightPx = 10))
    }

    private val container = Size(width = 1000f, height = 2000f)

    private fun placed(finger: Offset) = loupeTopLeft(
        finger = finger,
        loupeSizePx = 200f,
        gapPx = 100f,
        container = container,
        marginPx = 16f,
        minTopPx = 150f,
    )

    @Test
    fun `돋보기는 손가락 위 가운데에 뜬다`() {
        val topLeft = placed(Offset(500f, 1000f))

        assertEquals(400f, topLeft.x, 0.01f)
        assertEquals(700f, topLeft.y, 0.01f)
    }

    @Test
    fun `가장자리에서는 화면 밖으로 나가지 않는다`() {
        val left = placed(Offset(0f, 1000f))
        val right = placed(Offset(1000f, 1000f))

        assertEquals(16f, left.x, 0.01f)
        assertEquals(1000f - 200f - 16f, right.x, 0.01f)
    }

    @Test
    fun `위가 모자라면 손가락 옆으로 비킨다`() {
        val topLeft = placed(Offset(300f, 200f))

        assertTrue("손가락 오른쪽이어야 한다", topLeft.x >= 300f)
        assertTrue("조작부 밑이어야 한다", topLeft.y >= 150f)
    }

    @Test
    fun `위가 모자라고 오른쪽도 모자라면 왼쪽으로 비킨다`() {
        val topLeft = placed(Offset(950f, 200f))

        assertTrue(topLeft.x + 200f <= 950f)
    }
}
