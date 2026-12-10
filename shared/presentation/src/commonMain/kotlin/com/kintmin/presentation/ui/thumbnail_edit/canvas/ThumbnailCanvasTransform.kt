package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange

/**
 * 캔버스를 확대·축소하고 민다.
 *
 * **두 손가락은 언제나 캔버스 차지다.** 도구를 쓰는 동안 한 손가락이 캔버스를 밀면 선이 엉뚱한
 * 데 남으므로, 그때는 두 손가락만 받는다.
 *
 * [allowOneFinger] 는 **한 손가락이 할 일이 없을 때**만 켠다 — 도구를 고르지 않았거나, 펜 전용이라
 * 긋는 일을 펜이 맡았을 때다. 그때는 캔버스에 줘도 부딪칠 것이 없고, 주지 않으면 끌 수 없는
 * 화면으로 읽힌다.
 *
 * [yieldsToStylus] 이면 펜이 닿은 제스처가 끝날 때까지 캔버스를 움직이지 않는다. 펜을 쥔 손바닥이 함께 닿는다.
 */
suspend fun PointerInputScope.detectThumbnailCanvasTransform(
    allowOneFinger: Boolean,
    yieldsToStylus: Boolean,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    awaitEachGesture {
        transformCanvas(allowOneFinger = allowOneFinger, yieldsToStylus = yieldsToStylus, onTransform = onTransform)
    }
}

internal suspend fun AwaitPointerEventScope.transformCanvas(
    allowOneFinger: Boolean,
    yieldsToStylus: Boolean,
    onTransform: (centroid: Offset, pan: Offset, zoom: Float) -> Unit,
) {
    val down = awaitFirstDown(requireUnconsumed = false)
    var travel = 0f
    var isPanning = false
    var sawStylus = false

    do {
        val event = awaitPointerEvent()
        if (yieldsToStylus && event.changes.any { it.pressed && it.isStylus }) sawStylus = true
        if (sawStylus) continue
        val pressedCount = event.changes.count { it.pressed }

        if (pressedCount >= 2) {
            val zoom = event.calculateZoom()
            val pan = event.calculatePan()
            if (zoom == 1f && pan == Offset.Zero) continue

            isPanning = true
            onTransform(event.calculateCentroid(), pan, zoom)
            event.changes.forEach { it.consume() }
            continue
        }

        if (!allowOneFinger || pressedCount != 1) continue

        val change = event.changes.firstOrNull { it.id == down.id && it.pressed } ?: continue
        val delta = change.positionChange()
        if (delta == Offset.Zero) continue

        if (!isPanning) {
            // 두 번 누르기(전체 맞춤)를 먹지 않게 문턱을 넘은 뒤에만 민다.
            travel += delta.getDistance()
            if (travel < viewConfiguration.touchSlop) continue
            isPanning = true
        }

        onTransform(change.position, delta, 1f)
        change.consume()
    } while (event.changes.any { it.pressed })
}
