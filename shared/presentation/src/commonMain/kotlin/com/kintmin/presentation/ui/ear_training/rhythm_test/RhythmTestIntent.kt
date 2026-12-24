package com.kintmin.presentation.ui.ear_training.rhythm_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface RhythmTestIntent {

    data class OnSelectLevel(val level: EarTestLevel) : RhythmTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : RhythmTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : RhythmTestIntent
    data class OnClickCell(val hit: RhythmHit) : RhythmTestIntent
    data object OnStop : RhythmTestIntent
}
