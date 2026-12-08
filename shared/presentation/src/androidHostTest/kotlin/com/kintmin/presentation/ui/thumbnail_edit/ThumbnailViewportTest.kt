package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailViewportState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailViewportTest {

    private val container = IntSize(width = 1000, height = 2000)
    private val document = IntSize(width = 500, height = 500)

    /** 위 100, 아래 300 을 조작부가 덮은 자리. */
    private val visible = Rect(left = 0f, top = 100f, right = 1000f, bottom = 1700f)

    private fun laidOutState() = ThumbnailViewportState().apply {
        onLayout(containerSize = container, documentSize = document)
        setInsets(leftPx = 0f, topPx = 100f, rightPx = 0f, bottomPx = 300f)
        isPortrait = true
    }

    @Test
    fun `전체 맞춤은 짧은 쪽에 맞추고 여백을 남긴다`() {
        val fit = ThumbnailViewportState.fitScale(visible = visible, document = document)

        // 가로 1000 / 문서 500 = 2 배, 세로는 1600 / 500 = 3.2 배 — 작은 쪽에 여백 비율이 곱해진다
        assertEquals(2f * 0.92f, fit, 0.0001f)
    }

    @Test
    fun `크기를 모르면 1 배로 둔다`() {
        assertEquals(1f, ThumbnailViewportState.fitScale(Rect.Zero, document), 0f)
        assertEquals(1f, ThumbnailViewportState.fitScale(visible, IntSize.Zero), 0f)
    }

    @Test
    fun `조작부가 덮는 만큼 비켜서 가운데에 둔다`() {
        val scale = ThumbnailViewportState.fitScale(visible = visible, document = document)

        val centered = ThumbnailViewportState.centeredOffset(
            scale = scale,
            visible = visible,
            document = document,
        )

        // 보이는 자리(100~1700) 의 가운데다. 컨테이너 가운데라면 540 이 된다.
        assertEquals(440f, centered.y, 0.0001f)
        assertEquals(40f, centered.x, 0.0001f)
    }

    @Test
    fun `캔버스의 어느 모서리든 보이는 가운데까지 끌어올 수 있다`() {
        val scale = 4f

        val pulledUp = ThumbnailViewportState.clampOffset(
            offset = Offset(x = 0f, y = -99_999f),
            scale = scale,
            visible = visible,
            document = document,
            canReachEnds = false,
        )

        // 보이는 가운데는 y = 900. 문서 아래 끝(500)이 거기 오는 자리가 하한이다.
        assertEquals(900f - document.height * scale, pulledUp.y, 0.0001f)
    }

    @Test
    fun `세로에서는 캔버스 아래 끝을 보이는 영역 위쪽 띠까지 올릴 수 있다`() {
        val scale = 4f

        val pulledUp = ThumbnailViewportState.clampOffset(
            offset = Offset(x = 0f, y = -99_999f),
            scale = scale,
            visible = visible,
            document = document,
            canReachEnds = true,
        )

        // 보이는 영역(100~1700)의 위쪽 10% 띠인 y = 260 에 문서 아래 끝이 멈춘다.
        assertEquals(260f - document.height * scale, pulledUp.y, 0.0001f)
    }

    @Test
    fun `세로에서는 캔버스 위 끝을 보이는 영역 아래쪽 띠까지 내릴 수 있다`() {
        val pulledDown = ThumbnailViewportState.clampOffset(
            offset = Offset(x = 0f, y = 99_999f),
            scale = 4f,
            visible = visible,
            document = document,
            canReachEnds = true,
        )

        // 보이는 영역(100~1700)의 아래쪽 10% 띠인 y = 1540 에 문서 위 끝이 멈춘다.
        assertEquals(1540f, pulledDown.y, 0.0001f)
    }

    @Test
    fun `세로에서 끌어 올리는 중에도 transform 이 위쪽 띠까지 받는다`() {
        val state = laidOutState()

        state.transform(centroid = Offset.Zero, pan = Offset(x = 0f, y = -99_999f), zoom = 1f)

        val bottom = state.offset.y + document.height * state.scale
        assertEquals(260f, bottom, 0.0001f)
    }

    @Test
    fun `세로 화면이면 캔버스 자리가 가로로 넓어도 위쪽 띠까지 받는다`() {
        val state = ThumbnailViewportState().apply {
            onLayout(containerSize = IntSize(width = 1000, height = 900), documentSize = document)
            isPortrait = true
        }

        state.transform(centroid = Offset.Zero, pan = Offset(x = 0f, y = -99_999f), zoom = 1f)

        // 보이는 영역(0~900)의 위쪽 10% 띠인 y = 90 에 문서 아래 끝이 멈춘다.
        assertEquals(90f, state.offset.y + document.height * state.scale, 0.0001f)
    }

    @Test
    fun `가로 화면이면 캔버스 자리가 세로로 길어도 보이는 가운데까지만 받는다`() {
        val state = ThumbnailViewportState().apply {
            onLayout(containerSize = container, documentSize = document)
            isPortrait = false
        }

        state.transform(centroid = Offset.Zero, pan = Offset(x = 0f, y = -99_999f), zoom = 1f)

        assertEquals(1000f, state.offset.y + document.height * state.scale, 0.0001f)
    }

    @Test
    fun `캔버스를 화면 밖으로 완전히 밀어낼 수는 없다`() {
        val pushedAway = ThumbnailViewportState.clampOffset(
            offset = Offset(x = 99_999f, y = 99_999f),
            scale = 1f,
            visible = visible,
            document = document,
            canReachEnds = false,
        )

        // 문서 왼쪽 위 점이 보이는 가운데에 멈춘다 — 그 너머로는 나가지 않는다.
        assertEquals(500f, pushedAway.x, 0.0001f)
        assertEquals(900f, pushedAway.y, 0.0001f)
    }

    @Test
    fun `조작부 높이가 들어오면 다시 맞춘다`() {
        val state = ThumbnailViewportState()
        state.onLayout(containerSize = container, documentSize = document)
        val beforeInsets = state.offset

        state.setInsets(leftPx = 0f, topPx = 100f, rightPx = 0f, bottomPx = 300f)

        assertEquals(440f, state.offset.y, 0.0001f)
        assertTrue("조작부를 재기 전과 같은 자리입니다", beforeInsets.y != state.offset.y)
    }

    @Test
    fun `옆을 덮는 조작부도 비켜서 가운데에 둔다`() {
        val state = ThumbnailViewportState()
        state.onLayout(containerSize = IntSize(width = 2000, height = 1000), documentSize = document)

        state.setInsets(leftPx = 200f, topPx = 0f, rightPx = 0f, bottomPx = 0f)

        // 보이는 자리(200~2000) 의 가운데는 1100 이다. 세로 1000 에 맞춰 문서는 920 이 된다.
        val scaledWidth = document.width * state.scale
        assertEquals(1100f - scaledWidth / 2f, state.offset.x, 0.0001f)
        assertEquals(1000f * 0.92f, scaledWidth, 0.0001f)
    }

    @Test
    fun `가장 작은 배율은 전체 맞춤의 절반이다`() {
        val state = laidOutState()

        assertEquals(state.fitScale / 2f, state.minScale, 0.0001f)
    }

    @Test
    fun `줌은 가장 작은 배율과 도트 한계 사이로 묶인다`() {
        val state = laidOutState()

        state.transform(centroid = Offset.Zero, pan = Offset.Zero, zoom = 0.001f)
        assertEquals(state.minScale, state.scale, 0.0001f)

        state.transform(centroid = Offset.Zero, pan = Offset.Zero, zoom = 10_000f)
        assertEquals(ThumbnailViewportState.MAX_SCALE, state.scale, 0.0001f)
    }

    @Test
    fun `화면 위의 자리를 문서 좌표로 되돌린다`() {
        val state = laidOutState()
        state.transform(centroid = Offset.Zero, pan = Offset.Zero, zoom = 2f)

        val screen = Offset(x = 300f, y = 400f)
        val documentPosition = state.toDocument(screen)

        assertEquals((screen.x - state.offset.x) / state.scale, documentPosition.x, 0.0001f)
        assertEquals((screen.y - state.offset.y) / state.scale, documentPosition.y, 0.0001f)
    }

    @Test
    fun `전체 맞춤으로 돌아오면 캔버스가 다시 보이는 자리에 든다`() {
        val state = laidOutState()
        state.transform(centroid = Offset(x = 10f, y = 10f), pan = Offset(x = 900f, y = 900f), zoom = 8f)

        state.fitToVisibleArea()

        assertEquals(state.fitScale, state.scale, 0.0001f)
        assertTrue(state.offset.x >= 0f && state.offset.y >= visible.top)
    }
}
