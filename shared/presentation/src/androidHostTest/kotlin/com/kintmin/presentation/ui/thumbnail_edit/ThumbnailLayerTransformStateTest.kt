package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.geometry.Offset
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailHandle
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailLayerTransformState
import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailLayerTransformStateTest {

    private val placed = ThumbnailRect(left = 100f, top = 100f, right = 300f, bottom = 200f)

    private fun state() = ThumbnailLayerTransformState().apply { sync(placed) }

    private fun ThumbnailLayerTransformState.dragBy(
        dx: Float = 0f,
        dy: Float = 0f,
        snapLeft: List<Float> = emptyList(),
        snapTop: List<Float> = emptyList(),
        snapRight: List<Float> = emptyList(),
        snapBottom: List<Float> = emptyList(),
        snapDistancePx: Float = 0f,
    ) = drag(
        delta = Offset(x = dx, y = dy),
        snapLeft = snapLeft,
        snapTop = snapTop,
        snapRight = snapRight,
        snapBottom = snapBottom,
        snapDistancePx = snapDistancePx,
    )

    @Test
    fun `레이어 자리를 그대로 가져온다`() {
        assertEquals(placed, state().toThumbnailRect())
    }

    @Test
    fun `돌아간 그림의 변을 끌어도 반대쪽 변은 화면에서 제자리다`() {
        val state = state()

        // 90° 로 돌아간 그림. 로컬 가로로 40 늘린다.
        state.startResize(ThumbnailHandle.Right, rotationDeg = 90f)
        state.dragBy(dx = 40f)
        state.end()

        // 가운데가 (220, 150) 으로 옮겨 가지만 왼쪽 변의 그려진 자리 (200, 50) 은 그대로여야 한다.
        assertEquals(
            ThumbnailRect(left = 80f, top = 120f, right = 320f, bottom = 220f),
            state.toThumbnailRect(),
        )
    }

    @Test
    fun `돌아가지 않은 그림은 끌어도 반대쪽 변이 움직이지 않는다`() {
        val state = state()

        state.startResize(ThumbnailHandle.Right, rotationDeg = 0f)
        state.dragBy(dx = 40f)
        state.end()

        assertEquals(
            ThumbnailRect(left = 100f, top = 100f, right = 340f, bottom = 200f),
            state.toThumbnailRect(),
        )
    }

    @Test
    fun `옮기면 크기를 지키며 평행이동한다`() {
        val state = state()

        state.startMove()
        state.dragBy(dx = 50f, dy = -30f)
        state.end()

        assertEquals(
            ThumbnailRect(left = 150f, top = 70f, right = 350f, bottom = 170f),
            state.toThumbnailRect(),
        )
    }

    @Test
    fun `모서리를 끌면 비율이 그대로다`() {
        val state = state()

        state.startResize(ThumbnailHandle.BottomRight)
        // 가로로만 늘리려 해도 세로가 비율만큼 따라온다
        state.dragBy(dx = 200f, dy = 0f)
        state.end()

        val rect = state.toThumbnailRect()
        assertEquals(2f, rect.width / rect.height, 0.001f)
        // 반대쪽 모서리는 못 박혀 있다
        assertEquals(100f, rect.left, 0.001f)
        assertEquals(100f, rect.top, 0.001f)
    }

    @Test
    fun `모서리는 손가락에서 비율선에 가장 가까운 자리를 따른다`() {
        val state = state()

        state.startResize(ThumbnailHandle.BottomRight)
        state.dragBy(dx = 100f, dy = 100f)
        state.end()

        // 자유롭게 끌면 300x200(비율 1.5)이 됐을 자리. 비율 2 선 위로 내리면 320x160 이다.
        assertEquals(
            ThumbnailRect(left = 100f, top = 100f, right = 420f, bottom = 260f),
            state.toThumbnailRect(),
        )
    }

    @Test
    fun `반대쪽 모서리를 끌면 그쪽이 못 박힌다`() {
        val state = state()

        state.startResize(ThumbnailHandle.TopLeft)
        state.dragBy(dx = -100f, dy = -100f)
        state.end()

        val rect = state.toThumbnailRect()
        assertEquals(2f, rect.width / rect.height, 0.001f)
        assertEquals(300f, rect.right, 0.001f)
        assertEquals(200f, rect.bottom, 0.001f)
    }

    @Test
    fun `변을 끌면 그 방향만 늘어난다`() {
        val state = state()

        state.startResize(ThumbnailHandle.Right)
        state.dragBy(dx = 100f, dy = 100f)
        state.end()

        assertEquals(
            ThumbnailRect(left = 100f, top = 100f, right = 400f, bottom = 200f),
            state.toThumbnailRect(),
        )
    }

    @Test
    fun `모서리도 하한보다 작아지지 않는다`() {
        val state = state()

        state.startResize(ThumbnailHandle.BottomRight)
        state.dragBy(dx = -9999f, dy = -9999f)
        state.end()

        val rect = state.toThumbnailRect()
        // 비율 2 라 짧은 쪽(세로)이 하한에 걸리고 가로가 그 두 배가 된다
        assertEquals(ThumbnailLayerTransformState.MIN_SIDE_PX, rect.bottom - rect.top, 0.01f)
        assertEquals(2f, rect.width / rect.height, 0.001f)
    }

    @Test
    fun `모서리에서는 한 축만 붙고 비율은 지켜진다`() {
        val state = state()

        state.startResize(ThumbnailHandle.BottomRight)
        state.dragBy(dx = 97f, dy = 0f, snapRight = listOf(400f), snapDistancePx = 8f)

        val rect = state.toThumbnailRect()
        assertEquals(400f, rect.right, 0.01f)
        assertEquals(2f, rect.width / rect.height, 0.001f)
    }

    @Test
    fun `하한보다 작게 줄일 수 없다`() {
        val state = state()

        state.startResize(ThumbnailHandle.Right)
        state.dragBy(dx = -9999f)
        state.end()

        val rect = state.toThumbnailRect()
        assertEquals(ThumbnailLayerTransformState.MIN_SIDE_PX, rect.right - rect.left, 0.01f)
    }

    @Test
    fun `옮길 때 가까운 자리에 붙는다`() {
        val state = state()

        state.startMove()
        state.dragBy(dx = -97f, snapLeft = listOf(0f), snapDistancePx = 8f)

        assertEquals(0f, state.toThumbnailRect().left, 0.01f)
        assertEquals(200f, state.toThumbnailRect().right - state.toThumbnailRect().left, 0.01f)
    }

    @Test
    fun `끄는 중에는 문서가 자리를 덮지 않는다`() {
        val state = state()

        state.startMove()
        state.dragBy(dx = 50f)
        state.sync(placed)

        assertEquals(150f, state.toThumbnailRect().left, 0.01f)
    }
}
