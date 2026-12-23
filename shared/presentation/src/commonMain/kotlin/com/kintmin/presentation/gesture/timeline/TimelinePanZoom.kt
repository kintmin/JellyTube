package com.kintmin.presentation.gesture.timeline

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * 손가락을 모두 뗄 때까지 한 손가락은 화면 이동, 두 손가락은 확대/축소와 이동으로 [viewport] 를 움직인다.
 * 위아래 이동은 [onPanY] 가 받는다.
 */
internal suspend fun AwaitPointerEventScope.panAndZoom(viewport: TimelineViewportState, onPanY: (Float) -> Unit = {}) {
    while (true) {
        val event = awaitPointerEvent()
        // [pinchAcrossRows] 가 먼저 움직였다
        if (event.changes.none { it.pressed } || event.changes.any { it.isConsumed }) break
        viewport.panAndZoomBy(event, contentLeftPx = 0f, onPanY = onPanY)
    }
}

/**
 * 줄마다 제스처를 따로 받는 목록의 두 손가락 확대/축소. 목록을 감싼 자리에 붙인다.
 *
 * 두 손가락이 서로 다른 줄에 닿으면 어느 줄도 손가락이 둘인 것을 모른다. 그래서 줄보다 먼저 받아 소비한다.
 * 줄이 무언가를 끌고 있었으면 [onPinchStarted] 에서 되돌린다. [contentLeftPx] 는 시간축이 시작하는 자리다.
 */
internal suspend fun PointerInputScope.pinchAcrossRows(
    viewport: TimelineViewportState,
    contentLeftPx: Float,
    onPinchStarted: () -> Unit,
    onPanY: (Float) -> Unit,
) = awaitEachGesture {
    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    viewport.isTouched = true
    try {
        var isPinching = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount == 0) break
            if (pressedCount >= 2 && !isPinching) {
                isPinching = true
                onPinchStarted()
            }
            if (isPinching) viewport.panAndZoomBy(event, contentLeftPx, onPanY)
        }
    } finally {
        viewport.isTouched = false
    }
}

private fun TimelineViewportState.panAndZoomBy(event: PointerEvent, contentLeftPx: Float, onPanY: (Float) -> Unit) {
    if (event.changes.count { it.pressed } >= 2) {
        zoom(zoom = event.calculateZoom(), focusX = event.calculateCentroid().x - contentLeftPx)
    }
    val pan = event.calculatePan()
    pan(pan.x)
    onPanY(pan.y)
    event.changes.forEach(PointerInputChange::consume)
}
