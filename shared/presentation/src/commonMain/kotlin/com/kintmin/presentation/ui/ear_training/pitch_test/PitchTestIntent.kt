package com.kintmin.presentation.ui.ear_training.pitch_test

import com.kintmin.domain.ear_training.model.PitchTestPart
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface PitchTestIntent {

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : PitchTestIntent, ThrottledIntent
    data class OnClickListen(val part: PitchTestPart) : PitchTestIntent
    data class OnClickKey(val key: Int) : PitchTestIntent
    data object OnStop : PitchTestIntent
}
