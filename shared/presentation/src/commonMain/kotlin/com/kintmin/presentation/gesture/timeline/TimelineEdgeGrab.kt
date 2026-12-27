package com.kintmin.presentation.gesture.timeline

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp

/** 이 거리 안을 누르면 경계를 잡는다. 손잡이 그리기와 같은 값을 쓴다. */
internal val EDGE_TOUCH_RADIUS = 24.dp

/**
 * 조각 하나의 경계를 잡는 범위.
 *
 * 축소해서 조각이 좁아지면 양쪽 경계 범위가 조각 전체를 덮어 옮길 자리가 없어진다.
 * 그래서 조각 폭의 1/4까지만 쓰고, 가운데 절반은 항상 옮기기용으로 남긴다.
 */
internal fun edgeTouchRadiusPx(clipWidthPx: Float, maxRadiusPx: Float): Float =
    minOf(maxRadiusPx, clipWidthPx / 4f)

/** 손가락을 뗄 때까지 [onDrag] 로 손가락 시각을 알린다. 화면 가장자리에 닿으면 [autoScroller] 가 민다. */
internal suspend fun AwaitPointerEventScope.trackTimelineGrab(
    down: PointerInputChange,
    viewport: TimelineViewportState,
    autoScroller: TimelineEdgeAutoScroller,
    onDrag: (Long) -> Unit,
    onGrabEnded: () -> Unit,
) {
    autoScroller.start(pointerX = down.position.x, onScrolled = { x -> onDrag(viewport.msAt(x)) })

    // 제스처가 취소돼도 잡힘 표시가 남지 않도록 반드시 놓아 준다
    try {
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            // [pinchAcrossRows] 가 확대로 가져갔으면 놓는다
            if (!change.pressed || change.isConsumed) break
            if (change.positionChange() != Offset.Zero) {
                onDrag(viewport.msAt(change.position.x))
                autoScroller.update(change.position.x)
            }
            change.consume()
        }
    } finally {
        autoScroller.stop()
        onGrabEnded()
    }
}
