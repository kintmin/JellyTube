package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType

/**
 * 캔버스에 손가락이나 펜이 닿는 순간 [onTouched] 를 부른다.
 *
 * 도구 오버레이가 이벤트를 먹으므로 그보다 먼저 [PointerEventPass.Initial] 에서 엿보기만 한다.
 */
suspend fun PointerInputScope.detectThumbnailCanvasTouch(onTouched: (isStylus: Boolean) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onTouched(down.isStylus)
    }
}

/** 펜 뒤쪽 지우개 끝도 펜이다. */
val PointerInputChange.isStylus: Boolean
    get() = type == PointerType.Stylus || type == PointerType.Eraser
