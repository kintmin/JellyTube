package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailViewportState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailViewportTest {

    private val container = IntSize(width = 1000, height = 2000)
    private val document = IntSize(width = 500, height = 500)

    @Test
    fun `전체 맞춤은 짧은 쪽에 맞추고 여백을 남긴다`() {
        val fit = ThumbnailViewportState.fitScale(container = container, document = document)

        // 가로 1000 / 문서 500 = 2 배, 세로는 4 배 — 둘 중 작은 쪽에 여백 비율이 곱해진다
        assertEquals(2f * 0.92f, fit, 0.0001f)
    }

    @Test
    fun `크기를 모르면 1 배로 둔다`() {
        assertEquals(1f, ThumbnailViewportState.fitScale(IntSize.Zero, document), 0f)
        assertEquals(1f, ThumbnailViewportState.fitScale(container, IntSize.Zero), 0f)
    }

    @Test
    fun `캔버스가 화면보다 작으면 가운데에 둔다`() {
        val clamped = ThumbnailViewportState.clampOffset(
            offset = Offset(x = -9999f, y = 9999f),
            scale = 1f,
            container = container,
            document = document,
        )

        assertEquals(250f, clamped.x, 0f)
        assertEquals(750f, clamped.y, 0f)
    }

    @Test
    fun `캔버스가 화면보다 크면 가장자리 밖으로 나가지 않는다`() {
        val scale = 4f

        val pushedRight = ThumbnailViewportState.clampOffset(
            offset = Offset(x = 500f, y = 0f),
            scale = scale,
            container = container,
            document = document,
        )
        val pushedLeft = ThumbnailViewportState.clampOffset(
            offset = Offset(x = -5000f, y = 0f),
            scale = scale,
            container = container,
            document = document,
        )

        assertEquals(0f, pushedRight.x, 0f)
        assertEquals(container.width - document.width * scale, pushedLeft.x, 0f)
    }

    @Test
    fun `가장 작은 배율은 전체 맞춤의 절반이다`() {
        val state = ThumbnailViewportState()
        state.onLayout(containerSize = container, documentSize = document)

        assertEquals(state.fitScale / 2f, state.minScale, 0.0001f)
    }

    @Test
    fun `줌은 가장 작은 배율과 도트 한계 사이로 묶인다`() {
        val state = ThumbnailViewportState()
        state.onLayout(containerSize = container, documentSize = document)

        state.transform(centroid = Offset.Zero, pan = Offset.Zero, zoom = 0.001f)
        assertEquals(state.minScale, state.scale, 0.0001f)

        state.transform(centroid = Offset.Zero, pan = Offset.Zero, zoom = 10_000f)
        assertEquals(ThumbnailViewportState.MAX_SCALE, state.scale, 0.0001f)
    }

    @Test
    fun `화면 위의 자리를 문서 좌표로 되돌린다`() {
        val state = ThumbnailViewportState()
        state.onLayout(containerSize = container, documentSize = document)
        state.transform(centroid = Offset.Zero, pan = Offset.Zero, zoom = 2f)

        val screen = Offset(x = 300f, y = 400f)
        val document = state.toDocument(screen)

        assertEquals((screen.x - state.offset.x) / state.scale, document.x, 0.0001f)
        assertEquals((screen.y - state.offset.y) / state.scale, document.y, 0.0001f)
    }

    @Test
    fun `전체 맞춤으로 돌아오면 캔버스가 다시 화면 안에 든다`() {
        val state = ThumbnailViewportState()
        state.onLayout(containerSize = container, documentSize = document)
        state.transform(centroid = Offset(x = 10f, y = 10f), pan = Offset(x = 900f, y = 900f), zoom = 8f)

        state.fitToContainer()

        assertEquals(state.fitScale, state.scale, 0.0001f)
        assertTrue(state.offset.x >= 0f && state.offset.y >= 0f)
    }
}
