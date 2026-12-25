package com.kintmin.presentation.ui.ear_training.progression_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface ProgressionTestIntent {

    data class OnSelectTonality(val tonality: Tonality) : ProgressionTestIntent
    data class OnSelectLevel(val level: EarTestLevel) : ProgressionTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : ProgressionTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : ProgressionTestIntent
    data class OnClickChord(val chord: ProgressionChord) : ProgressionTestIntent
    data class OnClickSlot(val index: Int) : ProgressionTestIntent
    data object OnStop : ProgressionTestIntent
}
