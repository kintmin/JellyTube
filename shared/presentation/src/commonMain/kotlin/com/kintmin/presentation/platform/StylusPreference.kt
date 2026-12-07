package com.kintmin.presentation.platform

/** 기기 설정이 펜으로만 그리고 손가락으로는 넘기게 돼 있는지. 그런 설정이 없는 플랫폼은 false 다. */
expect fun prefersStylusOnlyDrawing(): Boolean
