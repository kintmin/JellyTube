package com.kintmin.presentation.ui.ear_training.rhythm_test

import com.kintmin.domain.ear_training.model.RhythmFeature
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.ui.melody_edit.view.melodyRollRows

/** 멜로디 만들기의 드럼 줄과 같은 이름. */
internal val RhythmLine.label: String?
    get() = drumMidi?.let { midi -> melodyRollRows(MelodyInstrument.DRUMS).first { it.midi == midi }.label }

/** 화면 낭독기가 읽는 칸의 이름. */
internal fun RhythmQuestion.spokenNameOf(hit: RhythmHit): String =
    listOfNotNull(hit.line.label, "${hit.cell / cellsPerBeat + 1}박의 ${hit.cell % cellsPerBeat + 1}번째 칸").joinToString()

/** 틀린 칸이 몇인지와, 칸에 어떻게 표시되는지. */
internal val RhythmTestUiState.missedCellsText: String
    get() {
        val missedCount = (question.answer - chosenHits).size
        val wrongCount = (chosenHits - question.answer).size
        return listOfNotNull(
            "놓친 칸 ${missedCount}개(테두리)".takeIf { missedCount > 0 },
            "잘못 채운 칸 ${wrongCount}개(X)".takeIf { wrongCount > 0 },
        ).joinToString()
    }

internal val RhythmFeature.description: String
    get() = when (this) {
        is RhythmFeature.Offbeat -> "엇박: 박과 박 사이에서 울립니다. ${beats.beatNames}의 뒤 칸입니다."
        is RhythmFeature.Syncopation -> "당김음: ${beats.beatNames}을 비우고 그 바로 앞에서 미리 울립니다."
        is RhythmFeature.Sixteenths -> "16분음표: ${beats.beatNames}의 네 칸이 모두 울립니다."
        RhythmFeature.Backbeat -> "백비트: 스네어가 2박과 4박에 울립니다. 가장 흔한 드럼의 뼈대입니다."
        RhythmFeature.BackbeatWithExtra -> "백비트 꾸미기: 2박과 4박의 스네어에 하나를 더했습니다."
        RhythmFeature.ShiftedBackbeat -> "백비트 비틀기: 2박과 4박의 스네어 가운데 하나를 옮겼습니다."
        RhythmFeature.HalfTime -> "하프타임: 스네어가 3박에만 울려 절반 빠르기처럼 느껴집니다."
    }

private val List<Int>.beatNames: String get() = joinToString { "${it + 1}박" }
