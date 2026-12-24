package com.kintmin.presentation.ui.ear_training.melody_variation_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface MelodyVariationTestIntent {

    data class OnSelectLevel(val level: EarTestLevel) : MelodyVariationTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : MelodyVariationTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : MelodyVariationTestIntent
    data class OnClickAnswer(val answer: MelodyVariation) : MelodyVariationTestIntent
    data object OnStop : MelodyVariationTestIntent
}
