package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * **두 손가락일 때만** 확대·축소와 이동을 본다.
 *
 * 한 손가락은 늘 도구 차지다 — 그리는 중에 캔버스가 함께 밀리면 선이 엉뚱한 데 남는다. 도구를
 * 고르지 않았을 때도 같은 규칙이라 "언제는 되고 언제는 안 되는" 자리가 없다.
 */
suspend fun PointerInputScope.detectTwoFingerTransform(
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            if (event.changes.count { it.pressed } < 2) continue

            val zoom = event.calculateZoom()
            val pan = event.calculatePan()
            if (zoom == 1f && pan == Offset.Zero) continue

            onTransform(event.calculateCentroid(), pan, zoom)
            event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}
