package com.kintmin.presentation.ui.ear_training.polyrhythm_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Polyrhythm
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface PolyrhythmTestIntent {

    data class OnSelectLevel(val level: EarTestLevel) : PolyrhythmTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : PolyrhythmTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : PolyrhythmTestIntent
    data class OnClickPolyrhythm(val polyrhythm: Polyrhythm) : PolyrhythmTestIntent
    data object OnStop : PolyrhythmTestIntent
}
