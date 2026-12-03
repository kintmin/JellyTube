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
import kotlin.math.abs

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

    /**
     * 모서리를 끄는 동안 지킬 가로세로 비율. **제스처를 시작할 때의 모양**이다 — 원본 그림의
     * 비율이 아니다. 변 핸들로 이미 늘여 둔 그림은 그 모양을 지켜야 한다.
     */
    private var aspectRatio = 1f

    private var resizeRotationDeg = 0f

    /** 크기를 바꾸기 시작할 때 반대쪽 변이 캔버스에 그려진 자리. */
    private var anchorOnCanvas = Offset.Zero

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

    /** [rotationDeg] 는 레이어가 돌아간 각도다. 끌어도 반대쪽 변이 화면에서 제자리에 있게 하는 데 쓴다. */
    fun startResize(handle: ThumbnailHandle, rotationDeg: Float = 0f) {
        activeHandle = handle
        beginGesture()
        resizeRotationDeg = rotationDeg
        anchorOnCanvas = rect.anchorPoint(handle).rotatedAround(pivot = rect.center, degrees = rotationDeg)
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
                rect = if (handle.isCorner) {
                    aspectLockedRect(
                        handle = handle,
                        snapX = if (handle.movesLeftEdge) snapLeft else snapRight,
                        snapY = if (handle.movesTopEdge) snapTop else snapBottom,
                        snapDistancePx = snapDistancePx,
                    )
                } else {
                    Rect(
                        left = if (handle.movesLeftEdge) horizontalSnap.snap(rawRect.left, snapLeft, snapDistancePx) else rawRect.left,
                        top = if (handle.movesTopEdge) verticalSnap.snap(rawRect.top, snapTop, snapDistancePx) else rawRect.top,
                        right = if (handle.movesRightEdge) horizontalSnap.snap(rawRect.right, snapRight, snapDistancePx) else rawRect.right,
                        bottom = if (handle.movesBottomEdge) verticalSnap.snap(rawRect.bottom, snapBottom, snapDistancePx) else rawRect.bottom,
                    ).withMinimumSize(handle = handle)
                }
                rect = rect.withAnchorOnCanvas(handle)
            }
        }
    }

    /**
     * 돌아간 그림은 사각형의 중심을 축으로 그려지므로, 한 변을 끌면 중심이 움직여 반대쪽 변이
     * 화면에서 미끄러진다. 반대쪽 변이 처음 그려진 자리에 남도록 사각형을 평행이동한다.
     */
    private fun Rect.withAnchorOnCanvas(handle: ThumbnailHandle): Rect {
        val shown = anchorPoint(handle).rotatedAround(pivot = center, degrees = resizeRotationDeg)
        return translate(anchorOnCanvas - shown)
    }

    /**
     * 모서리를 끈 결과. **반대쪽 모서리를 못 박고 비율을 지킨다.**
     *
     * 손가락은 비율선 위에 있지 않으므로 그 선에서 가장 가까운 점으로 내린다 — 두 변 중 긴 쪽만
     * 따르면 대각선 근처에서 따르는 축이 바뀌며 튄다.
     *
     * **붙는 것은 한 축뿐이다.** 비율이 묶여 있어 두 축을 함께 붙이면 비율이 깨진다. 둘 다 붙을
     * 자리에 있으면 더 가까운 쪽을 따른다.
     */
    private fun aspectLockedRect(
        handle: ThumbnailHandle,
        snapX: List<Float>,
        snapY: List<Float>,
        snapDistancePx: Float,
    ): Rect {
        val anchorX = if (handle.movesLeftEdge) rawRect.right else rawRect.left
        val anchorY = if (handle.movesTopEdge) rawRect.bottom else rawRect.top
        val cornerX = if (handle.movesLeftEdge) rawRect.left else rawRect.right
        val cornerY = if (handle.movesTopEdge) rawRect.top else rawRect.bottom

        val snappedX = horizontalSnap.snap(cornerX, snapX, snapDistancePx)
        val snappedY = verticalSnap.snap(cornerY, snapY, snapDistancePx)
        val pullX = abs(snappedX - cornerX)
        val pullY = abs(snappedY - cornerY)

        val height = when {
            horizontalSnap.isSnapped && (!verticalSnap.isSnapped || pullX <= pullY) ->
                abs(snappedX - anchorX) / aspectRatio

            verticalSnap.isSnapped -> abs(snappedY - anchorY)

            else -> projectedHeight(width = abs(cornerX - anchorX), height = abs(cornerY - anchorY))
        }

        // 두 변 모두 하한을 지켜야 하므로 비율이 긴 쪽이 기준이 된다.
        val minHeight = maxOf(MIN_SIDE_PX, MIN_SIDE_PX / aspectRatio)
        val lockedHeight = height.coerceAtLeast(minHeight)
        val lockedWidth = lockedHeight * aspectRatio

        return Rect(
            left = if (handle.movesLeftEdge) anchorX - lockedWidth else anchorX,
            top = if (handle.movesTopEdge) anchorY - lockedHeight else anchorY,
            right = if (handle.movesLeftEdge) anchorX else anchorX + lockedWidth,
            bottom = if (handle.movesTopEdge) anchorY else anchorY + lockedHeight,
        )
    }

    /** 비율선 위에서 손가락에 가장 가까운 점의 높이. */
    private fun projectedHeight(width: Float, height: Float): Float =
        (width * aspectRatio + height) / (aspectRatio * aspectRatio + 1f)

    fun toThumbnailRect() = ThumbnailRect(
        left = rect.left,
        top = rect.top,
        right = rect.right,
        bottom = rect.bottom,
    )

    private fun beginGesture() {
        rawRect = rect
        aspectRatio = if (rect.height > 0f) rect.width / rect.height else 1f
        horizontalSnap.reset()
        verticalSnap.reset()
    }

    companion object {

        /** 이보다 작아지면 다시 잡을 핸들이 겹쳐 손댈 수 없게 된다. */
        const val MIN_SIDE_PX = 16f
    }
}

/** [handle] 의 맞은편. 변이면 그 변의 가운데이고 모서리면 맞은편 모서리다. */
private fun Rect.anchorPoint(handle: ThumbnailHandle) = Offset(
    x = when {
        handle.movesLeftEdge -> right
        handle.movesRightEdge -> left
        else -> center.x
    },
    y = when {
        handle.movesTopEdge -> bottom
        handle.movesBottomEdge -> top
        else -> center.y
    },
)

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
