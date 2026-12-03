package com.kintmin.presentation.ui.thumbnail_edit.palette

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * 면이나 바를 짚고 끄는 동안 위치를 알린다. 짚는 순간에도 알린다 — 끌지 않고 눌러도 색이 골라진다.
 *
 * 부모의 스크롤이 가로채지 못하게 **짚은 손가락의 이벤트를 먹는다.**
 */
internal suspend fun PointerInputScope.detectColorDrag(
    onPosition: (Offset) -> Unit,
    onFinished: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown()
        down.consume()
        onPosition(down.position)

        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            change.consume()
            onPosition(change.position)
        }
        onFinished()
    }
}
