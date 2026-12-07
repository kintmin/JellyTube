package com.kintmin.presentation.platform

// Android 에는 시스템 단위의 펜 전용 설정이 없다. 첫 펜 입력으로만 켠다.
actual fun prefersStylusOnlyDrawing(): Boolean = false
