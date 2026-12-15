package com.kintmin.presentation.platform.device

import android.view.MotionEvent
import androidx.compose.ui.input.pointer.PointerEvent

// Android 에는 시스템 단위의 펜 전용 설정이 없다. 첫 펜 입력으로만 켠다.
actual fun prefersStylusOnlyDrawing(): Boolean = false

// Compose 의 isPrimaryPressed 는 마우스 왼쪽 버튼 비트도 참으로 본다. 닿기만 해도 그 비트를 싣는 펜에서는
// 모든 획이 지우는 획이 되므로, 펜 버튼 비트만 원본 이벤트에서 읽는다. 원본이 없으면 누르지 않은 것으로 본다.
actual val PointerEvent.isStylusButtonPressed: Boolean
    get() = (motionEvent?.buttonState ?: 0) and STYLUS_BUTTONS != 0

private const val STYLUS_BUTTONS = MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_STYLUS_SECONDARY
