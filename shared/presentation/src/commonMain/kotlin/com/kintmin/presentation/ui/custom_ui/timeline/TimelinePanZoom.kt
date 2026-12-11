package com.kintmin.presentation.ui.custom_ui.timeline

import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange

/** 손가락을 모두 뗄 때까지 한 손가락은 화면 이동, 두 손가락은 확대/축소와 이동으로 [viewport] 를 움직인다. */
internal suspend fun AwaitPointerEventScope.panAndZoom(viewport: TimelineViewportState) {
    while (true) {
        val event = awaitPointerEvent()
        val pressedChanges = event.changes.filter { it.pressed }
        if (pressedChanges.isEmpty()) break

        if (pressedChanges.size >= 2) {
            viewport.zoom(zoom = event.calculateZoom(), focusX = event.calculateCentroid().x)
        }
        viewport.pan(event.calculatePan().x)
        event.changes.forEach(PointerInputChange::consume)
    }
}
