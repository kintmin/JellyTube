package com.kintmin.presentation.ui.ear_training.bass_line_test

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface BassLineTestIntent {

    data class OnSelectTonality(val tonality: Tonality) : BassLineTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : BassLineTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : BassLineTestIntent
    data class OnClickKey(val key: Int) : BassLineTestIntent
    data class OnClickSlot(val index: Int) : BassLineTestIntent
    data object OnStop : BassLineTestIntent
}
