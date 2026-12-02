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
    fun `모서리를 끌면 그 두 변만 움직인다`() {
        val state = state()

        state.startResize(ThumbnailHandle.BottomRight)
        state.dragBy(dx = 100f, dy = 100f)
        state.end()

        assertEquals(
            ThumbnailRect(left = 100f, top = 100f, right = 400f, bottom = 300f),
            state.toThumbnailRect(),
        )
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
        // 크기는 그대로다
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
