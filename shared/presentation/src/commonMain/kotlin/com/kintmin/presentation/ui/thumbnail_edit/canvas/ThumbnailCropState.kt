package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditDocument
import kotlin.math.roundToInt

/**
 * 자르는 중인 범위. 문서 좌표이고, **손을 뗄 때까지 문서를 건드리지 않는다** — 끄는 동안 캔버스
 * 크기를 바꾸면 매 프레임 다시 굽게 된다.
 */
@Stable
class ThumbnailCropState {

    var rect by mutableStateOf(Rect.Zero)
        private set

    var activeHandle by mutableStateOf<ThumbnailHandle?>(null)
        private set

    /**
     * 붙기 전의 자리. **끈 거리는 여기에 쌓는다** — 붙은 값에 쌓으면 자석이 되돌린 만큼이 매번
     * 사라져, 손가락이 아무리 멀리 가도 영영 떨어지지 않는다.
     */
    private var rawRect = Rect.Zero

    private val horizontalSnap = ThumbnailSnapTracker()
    private val verticalSnap = ThumbnailSnapTracker()

    fun reset(documentSize: IntSize) {
        rect = Rect(
            left = 0f,
            top = 0f,
            right = documentSize.width.toFloat(),
            bottom = documentSize.height.toFloat(),
        )
        rawRect = rect
        activeHandle = null
        horizontalSnap.reset()
        verticalSnap.reset()
    }

    fun startDrag(handle: ThumbnailHandle) {
        activeHandle = handle
        rawRect = rect
        horizontalSnap.reset()
        verticalSnap.reset()
    }

    fun endDrag() {
        activeHandle = null
        horizontalSnap.reset()
        verticalSnap.reset()
    }

    /**
     * 끈 만큼 범위를 바꾼다. [snapDistancePx] 는 문서 좌표로 환산된 거리다 — 배율이 달라져도
     * 손맛이 같으려면 화면 거리를 나눠서 넘겨야 한다.
     */
    fun drag(
        delta: Offset,
        snapX: List<Float>,
        snapY: List<Float>,
        snapDistancePx: Float,
    ) {
        val handle = activeHandle ?: return
        rawRect = rawRect.draggedBy(handle = handle, delta = delta).constrained(handle = handle)

        // 상한에 닿은 변에는 자석을 걸지 않는다. 벽에 밀어붙인 변을 가까운 자리로 몇 px 당기면
        // 상한에 영영 닿지 못한다 — 큰 그림으로 연 문서는 바탕 그림의 끝이 바로 그 앞이다.
        val maxSide = ThumbnailEditDocument.MAX_SIDE_PX.toFloat()
        val isWidthCapped = rawRect.width >= maxSide
        val isHeightCapped = rawRect.height >= maxSide
        if (isWidthCapped) horizontalSnap.reset()
        if (isHeightCapped) verticalSnap.reset()

        val snapped = Rect(
            left = if (handle.movesLeftEdge && !isWidthCapped) {
                horizontalSnap.snap(rawRect.left, snapX, snapDistancePx)
            } else {
                rawRect.left
            },
            top = if (handle.movesTopEdge && !isHeightCapped) {
                verticalSnap.snap(rawRect.top, snapY, snapDistancePx)
            } else {
                rawRect.top
            },
            right = if (handle.movesRightEdge && !isWidthCapped) {
                horizontalSnap.snap(rawRect.right, snapX, snapDistancePx)
            } else {
                rawRect.right
            },
            bottom = if (handle.movesBottomEdge && !isHeightCapped) {
                verticalSnap.snap(rawRect.bottom, snapY, snapDistancePx)
            } else {
                rawRect.bottom
            },
        )

        rect = snapped.constrained(handle = handle)
    }

    /** 문서에 적용할 정수 범위. */
    fun toCropBounds() = CropBounds(
        left = rect.left.roundToInt(),
        top = rect.top.roundToInt(),
        right = rect.right.roundToInt(),
        bottom = rect.bottom.roundToInt(),
    )

    data class CropBounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

    companion object {

        /** 붙는 거리. 떨어지는 거리는 그 두 배다 — 경계에서 떨리지 않게 한다. */
        const val SNAP_ENTER_DP = 8f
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

/**
 * 상한과 하한에 맞춘다. **끌고 있는 변만 움직인다** — 반대쪽을 함께 밀면 잡지 않은 자리가
 * 따라 움직여 손에서 미끄러진다.
 */
private fun Rect.constrained(handle: ThumbnailHandle): Rect {
    val minSide = ThumbnailEditDocument.MIN_SIDE_PX.toFloat()
    val maxSide = ThumbnailEditDocument.MAX_SIDE_PX.toFloat()

    var left = left
    var right = right
    when {
        handle.movesLeftEdge -> left = left.coerceIn(right - maxSide, right - minSide)
        handle.movesRightEdge -> right = right.coerceIn(left + minSide, left + maxSide)
    }

    var top = top
    var bottom = bottom
    when {
        handle.movesTopEdge -> top = top.coerceIn(bottom - maxSide, bottom - minSide)
        handle.movesBottomEdge -> bottom = bottom.coerceIn(top + minSide, top + maxSide)
    }

    return Rect(left = left, top = top, right = right, bottom = bottom)
}

@Composable
fun rememberThumbnailCropState(): ThumbnailCropState = remember { ThumbnailCropState() }
