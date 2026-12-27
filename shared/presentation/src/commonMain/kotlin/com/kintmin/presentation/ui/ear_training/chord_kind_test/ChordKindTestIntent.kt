package com.kintmin.presentation.ui.ear_training.chord_kind_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface ChordKindTestIntent {

    data class OnSelectLevel(val level: EarTestLevel) : ChordKindTestIntent

    /** 듣기, 확인, 다음 문제가 한 버튼이다. 두 번 눌리면 채점 결과를 보기 전에 다음 문제로 넘어간다. */
    data object OnClickProceed : ChordKindTestIntent, ThrottledIntent
    data class OnClickListen(val part: EarTestPart) : ChordKindTestIntent
    data class OnClickKind(val kind: ChordKind) : ChordKindTestIntent
    data object OnStop : ChordKindTestIntent
}
