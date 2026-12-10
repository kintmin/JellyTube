package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed

/**
 * 캔버스에 손가락이나 펜이 닿는 순간 [onTouched] 를, 그 제스처에 펜이 내려오면 [onStylus] 를 부른다.
 *
 * 도구 오버레이가 이벤트를 먹으므로 그보다 먼저 [PointerEventPass.Initial] 에서 엿보기만 한다.
 */
suspend fun PointerInputScope.detectThumbnailCanvasTouch(onTouched: () -> Unit, onStylus: () -> Unit) {
    awaitEachGesture { watchCanvasTouch(onTouched = onTouched, onStylus = onStylus) }
}

internal suspend fun AwaitPointerEventScope.watchCanvasTouch(onTouched: () -> Unit, onStylus: () -> Unit) {
    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
    onTouched()
    if (down.isStylus) {
        onStylus()
        return
    }
    // 손바닥을 먼저 얹고 펜을 대는 일이 흔하다. 첫 포인터만 보면 그 펜을 놓친다.
    do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        if (event.changes.any { it.isStylus && it.changedToDownIgnoreConsumed() }) {
            onStylus()
            return
        }
    } while (!event.isAllUp)
}

/** 펜 뒤쪽 지우개 끝도 펜이다. */
val PointerInputChange.isStylus: Boolean
    get() = type == PointerType.Stylus || type == PointerType.Eraser

/**
 * 마지막 포인터가 떨어졌는지. 눌린 포인터가 없다는 것만으로는 모자란다 — 펜 호버 이벤트에는
 * 얹어 둔 손바닥이 실리지 않을 수 있다.
 */
internal val PointerEvent.isAllUp: Boolean
    get() = type == PointerEventType.Release && changes.none { it.pressed }
