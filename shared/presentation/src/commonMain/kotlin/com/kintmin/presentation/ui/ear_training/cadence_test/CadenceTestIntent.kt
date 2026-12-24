package com.kintmin.presentation.ui.ear_training.cadence_test

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface CadenceTestIntent {

    data class OnSelectTonality(val tonality: Tonality) : CadenceTestIntent
    data class OnSelectLevel(val level: EarTestLevel) : CadenceTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : CadenceTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : CadenceTestIntent
    data class OnClickCadence(val cadence: Cadence) : CadenceTestIntent
    data object OnStop : CadenceTestIntent
}
