package com.kintmin.presentation.ui.ear_training.melody_dictation_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface MelodyDictationTestIntent {

    data class OnSelectTonality(val tonality: Tonality) : MelodyDictationTestIntent
    data class OnSelectLevel(val level: EarTestLevel) : MelodyDictationTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : MelodyDictationTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : MelodyDictationTestIntent
    data class OnSelectBar(val bar: Int) : MelodyDictationTestIntent

    /** 옮기지 않고 눌렀다 뗐다. 이미 그 음이 있으면 지운다. */
    data class OnTapCell(val cell: Int, val step: Int) : MelodyDictationTestIntent

    /** 누른 채 위아래로 옮겨 [step] 에서 뗐다. null 이면 비운다. */
    data class OnPlaceNote(val cell: Int, val step: Int?) : MelodyDictationTestIntent
    data object OnStop : MelodyDictationTestIntent
}
