package com.kintmin.presentation.platform.device

import androidx.compose.ui.input.pointer.PointerEvent
import platform.UIKit.UIPencilInteraction

// 설정 > Apple Pencil > "Apple Pencil로만 그리기".
actual fun prefersStylusOnlyDrawing(): Boolean = UIPencilInteraction.prefersPencilOnlyDrawing

// Apple Pencil 에는 옆 버튼이 없다. 손이 닿기만 해도 첫째 버튼으로 실릴 수 있어 버튼 값을 읽지 않는다.
actual val PointerEvent.isStylusButtonPressed: Boolean get() = false
