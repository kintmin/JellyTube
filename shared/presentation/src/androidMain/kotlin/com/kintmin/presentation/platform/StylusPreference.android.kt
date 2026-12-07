package com.kintmin.presentation.platform

import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed

// Android 에는 시스템 단위의 펜 전용 설정이 없다. 첫 펜 입력으로만 켠다.
actual fun prefersStylusOnlyDrawing(): Boolean = false

// 펜의 첫째·둘째 버튼이 여기에 함께 실린다. 닿기만 한 펜에는 실리지 않는다.
actual val PointerEvent.isStylusButtonPressed: Boolean
    get() = buttons.isPrimaryPressed || buttons.isSecondaryPressed
