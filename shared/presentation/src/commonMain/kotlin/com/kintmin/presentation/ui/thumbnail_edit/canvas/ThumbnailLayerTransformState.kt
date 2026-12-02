package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.kintmin.domain.thumbnail_edit.model.ThumbnailRect

/**
 * 옮기거나 크기를 바꾸는 중인 레이어 자리. **손을 뗄 때까지 문서를 건드리지 않는다** — 끄는 동안
 * 문서를 바꾸면 매 프레임 캔버스를 다시 굽게 된다.
 */
@Stable
class ThumbnailLayerTransformState {

    var rect by mutableStateOf(Rect.Zero)
        private set

    var activeHandle by mutableStateOf<ThumbnailHandle?>(null)
        private set

    var isMoving by mutableStateOf(false)
        private set

    val isActive: Boolean get() = isMoving || activeHandle != null

    /** 붙기 전의 자리. 끈 거리는 여기에 쌓아야 자석이 되돌린 만큼이 사라지지 않는다. */
    private var rawRect = Rect.Zero

    private val horizontalSnap = ThumbnailSnapTracker()
    private val verticalSnap = ThumbnailSnapTracker()

    /** 문서가 바뀌면 그 자리로 맞춘다. 끄는 중에는 손이 기준이라 건드리지 않는다. */
    fun sync(dstRect: ThumbnailRect) {
        if (isActive) return
        rect = Rect(
            left = dstRect.left,
            top = dstRect.top,
            right = dstRect.right,
            bottom = dstRect.bottom,
        )
        rawRect = rect
    }

    fun startMove() {
        isMoving = true
        beginGesture()
    }

    fun startResize(handle: ThumbnailHandle) {
        activeHandle = handle
        beginGesture()
    }

    fun end() {
        isMoving = false
        activeHandle = null
        horizontalSnap.reset()
        verticalSnap.reset()
    }

    /**
     * [snapLeft]·[snapTop] 은 **왼쪽 위 모서리가 맞춰질 값들**이다. 옮길 때는 한 점만 붙이면
     * 되므로, 가운데 정렬이나 오른쪽 맞춤도 그 점의 값으로 미리 바꿔 넘긴다.
     */
    fun drag(
        delta: Offset,
        snapLeft: List<Float>,
        snapTop: List<Float>,
        snapRight: List<Float>,
        snapBottom: List<Float>,
        snapDistancePx: Float,
    ) {
        val handle = activeHandle
        when {
            isMoving -> {
                rawRect = rawRect.translate(delta.x, delta.y)
                val left = horizontalSnap.snap(rawRect.left, snapLeft, snapDistancePx)
                val top = verticalSnap.snap(rawRect.top, snapTop, snapDistancePx)
                rect = Rect(
                    left = left,
                    top = top,
                    right = left + rawRect.width,
                    bottom = top + rawRect.height,
                )
            }

            handle != null -> {
                rawRect = rawRect.draggedBy(handle = handle, delta = delta).withMinimumSize(handle = handle)
                rect = Rect(
                    left = if (handle.movesLeftEdge) horizontalSnap.snap(rawRect.left, snapLeft, snapDistancePx) else rawRect.left,
                    top = if (handle.movesTopEdge) verticalSnap.snap(rawRect.top, snapTop, snapDistancePx) else rawRect.top,
                    right = if (handle.movesRightEdge) horizontalSnap.snap(rawRect.right, snapRight, snapDistancePx) else rawRect.right,
                    bottom = if (handle.movesBottomEdge) verticalSnap.snap(rawRect.bottom, snapBottom, snapDistancePx) else rawRect.bottom,
                ).withMinimumSize(handle = handle)
            }
        }
    }

    fun toThumbnailRect() = ThumbnailRect(
        left = rect.left,
        top = rect.top,
        right = rect.right,
        bottom = rect.bottom,
    )

    private fun beginGesture() {
        rawRect = rect
        horizontalSnap.reset()
        verticalSnap.reset()
    }

    companion object {

        /** 이보다 작아지면 다시 잡을 핸들이 겹쳐 손댈 수 없게 된다. */
        const val MIN_SIDE_PX = 16f
    }
}

private fun ThumbnailSnapTracker.snap(value: Float, targets: List<Float>, distance: Float) =
    apply(value = value, targets = targets, enterDistance = distance, exitDistance = distance * 2f)

private fun Rect.draggedBy(handle: ThumbnailHandle, delta: Offset) = Rect(
    left = if (handle.movesLeftEdge) left + delta.x else left,
    top = if (handle.movesTopEdge) top + delta.y else top,
    right = if (handle.movesRightEdge) right + delta.x else right,
    bottom = if (handle.movesBottomEdge) bottom + delta.y else bottom,
)

/** 끌고 있는 변만 되돌린다 — 반대쪽을 함께 밀면 잡지 않은 자리가 따라 움직인다. */
private fun Rect.withMinimumSize(handle: ThumbnailHandle): Rect {
    val minSide = ThumbnailLayerTransformState.MIN_SIDE_PX
    var left = left
    var right = right
    if (right - left < minSide) {
        if (handle.movesLeftEdge) left = right - minSide else right = left + minSide
    }

    var top = top
    var bottom = bottom
    if (bottom - top < minSide) {
        if (handle.movesTopEdge) top = bottom - minSide else bottom = top + minSide
    }

    return Rect(left = left, top = top, right = right, bottom = bottom)
}

@Composable
fun rememberThumbnailLayerTransformState(): ThumbnailLayerTransformState =
    remember { ThumbnailLayerTransformState() }
