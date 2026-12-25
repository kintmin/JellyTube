package com.kintmin.presentation.ui.ear_training.melody_chord_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface MelodyChordTestIntent {

    data class OnSelectLevel(val level: EarTestLevel) : MelodyChordTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : MelodyChordTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : MelodyChordTestIntent
    data class OnClickAnswer(val answer: MelodyChordAnswer) : MelodyChordTestIntent
    data object OnStop : MelodyChordTestIntent
}
