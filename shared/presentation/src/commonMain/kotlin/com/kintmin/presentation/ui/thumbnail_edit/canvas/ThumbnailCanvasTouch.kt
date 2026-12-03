package com.kintmin.presentation.ui.thumbnail_edit.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope

/**
 * 캔버스에 손가락이 닿는 순간 [onTouched] 를 부른다.
 *
 * 도구 오버레이가 이벤트를 먹으므로 그보다 먼저 [PointerEventPass.Initial] 에서 엿보기만 한다.
 */
suspend fun PointerInputScope.detectThumbnailCanvasTouch(onTouched: () -> Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onTouched()
    }
}
