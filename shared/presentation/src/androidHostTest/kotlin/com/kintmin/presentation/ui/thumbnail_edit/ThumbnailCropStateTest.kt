package com.kintmin.presentation.ui.thumbnail_edit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailCropState
import com.kintmin.presentation.ui.thumbnail_edit.canvas.ThumbnailHandle
import org.junit.Assert.assertEquals
import org.junit.Test

class ThumbnailCropStateTest {

    private val documentSize = IntSize(width = 1000, height = 800)

    private fun state() = ThumbnailCropState().apply { reset(documentSize) }

    private fun ThumbnailCropState.dragBy(handle: ThumbnailHandle, dx: Float = 0f, dy: Float = 0f) {
        startDrag(handle)
        drag(delta = Offset(x = dx, y = dy), snapX = emptyList(), snapY = emptyList(), snapDistancePx = 0f)
        endDrag()
    }

    @Test
    fun `바탕 그림의 끝이 코앞이어도 상한까지 키울 수 있다`() {
        // 큰 그림으로 연 문서는 한 변만 상한에 닿아 있다. 나머지 변의 바탕 그림 끝이 상한
        // 바로 앞이라, 그 자리에 붙어 버리면 2048 에 영영 닿지 못한다.
        val state = ThumbnailCropState().apply {
            reset(IntSize(width = ThumbnailEditDocument.MAX_SIDE_PX, height = 2044))
        }

        state.startDrag(ThumbnailHandle.Bottom)
        state.drag(delta = Offset(x = 0f, y = 20f), snapX = emptyList(), snapY = listOf(0f, 2044f), snapDistancePx = 48f)
        state.endDrag()

        assertEquals(ThumbnailEditDocument.MAX_SIDE_PX, state.toCropBounds().bottom)
    }

    @Test
    fun `모서리를 끌면 두 변 모두 상한까지 간다`() {
        val state = state()

        state.startDrag(ThumbnailHandle.BottomRight)
        state.drag(
            delta = Offset(x = 5000f, y = 5000f),
            snapX = listOf(0f, 1000f),
            snapY = listOf(0f, 800f),
            snapDistancePx = 48f,
        )
        state.endDrag()

        val bounds = state.toCropBounds()
        assertEquals(ThumbnailEditDocument.MAX_SIDE_PX, bounds.right)
        assertEquals(ThumbnailEditDocument.MAX_SIDE_PX, bounds.bottom)
    }

    @Test
    fun `처음에는 캔버스 전체를 잡는다`() {
        val bounds = state().toCropBounds()

        assertEquals(ThumbnailCropState.CropBounds(left = 0, top = 0, right = 1000, bottom = 800), bounds)
    }

    @Test
    fun `끄는 변만 움직인다`() {
        val state = state()

        state.dragBy(ThumbnailHandle.Right, dx = -200f)

        assertEquals(ThumbnailCropState.CropBounds(left = 0, top = 0, right = 800, bottom = 800), state.toCropBounds())
    }

    @Test
    fun `모서리는 두 변을 함께 움직인다`() {
        val state = state()

        state.dragBy(ThumbnailHandle.TopLeft, dx = 100f, dy = 50f)

        assertEquals(ThumbnailCropState.CropBounds(left = 100, top = 50, right = 1000, bottom = 800), state.toCropBounds())
    }

    @Test
    fun `캔버스 밖으로 끌면 그만큼 넓어진다`() {
        val state = state()

        state.dragBy(ThumbnailHandle.Left, dx = -300f)

        assertEquals(-300, state.toCropBounds().left)
    }

    @Test
    fun `하한보다 작게 줄일 수 없다`() {
        val state = state()

        state.dragBy(ThumbnailHandle.Right, dx = -9999f)

        val bounds = state.toCropBounds()
        assertEquals(ThumbnailEditDocument.MIN_SIDE_PX, bounds.right - bounds.left)
    }

    @Test
    fun `상한보다 크게 늘릴 수 없다`() {
        val state = state()

        state.dragBy(ThumbnailHandle.Bottom, dy = 9999f)

        val bounds = state.toCropBounds()
        assertEquals(ThumbnailEditDocument.MAX_SIDE_PX, bounds.bottom - bounds.top)
    }

    @Test
    fun `가까운 경계에 자석처럼 붙는다`() {
        val state = state()

        state.startDrag(ThumbnailHandle.Right)
        state.drag(
            delta = Offset(x = -197f, y = 0f),
            snapX = listOf(800f),
            snapY = emptyList(),
            snapDistancePx = 8f,
        )

        assertEquals(800, state.toCropBounds().right)
    }

    @Test
    fun `자석에 붙어 있어도 조금씩 계속 끌면 떨어진다`() {
        val state = state()

        state.startDrag(ThumbnailHandle.Right)
        // 한 번에 5px 씩 — 매번 붙는 거리 안이지만 쌓인 거리는 100px 다.
        repeat(20) {
            state.drag(
                delta = Offset(x = -5f, y = 0f),
                snapX = listOf(1000f),
                snapY = emptyList(),
                snapDistancePx = 8f,
            )
        }

        assertEquals(900, state.toCropBounds().right)
    }

    @Test
    fun `붙을 거리 밖이면 끈 자리에 그대로 둔다`() {
        val state = state()

        state.startDrag(ThumbnailHandle.Right)
        state.drag(
            delta = Offset(x = -150f, y = 0f),
            snapX = listOf(800f),
            snapY = emptyList(),
            snapDistancePx = 8f,
        )

        assertEquals(850, state.toCropBounds().right)
    }
}
