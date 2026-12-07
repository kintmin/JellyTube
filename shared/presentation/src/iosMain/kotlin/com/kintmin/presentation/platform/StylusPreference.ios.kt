package com.kintmin.presentation.platform

import platform.UIKit.UIPencilInteraction

// 설정 > Apple Pencil > "Apple Pencil로만 그리기".
actual fun prefersStylusOnlyDrawing(): Boolean = UIPencilInteraction.prefersPencilOnlyDrawing
