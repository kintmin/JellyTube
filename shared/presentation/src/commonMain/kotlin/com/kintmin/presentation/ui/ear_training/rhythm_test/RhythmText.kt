package com.kintmin.presentation.ui.ear_training.rhythm_test

import com.kintmin.domain.ear_training.model.RhythmFeature
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.rule.feature
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.label
import com.kintmin.presentation.ui.melody_edit.view.melodyRollRows

internal val RhythmTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "리듬을 듣고 옮겨 찍으세요"
        Phase.ANSWERING -> if (sounding?.isLeadIn == true) "예비 박입니다" else "어느 칸에서 울렸나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

internal val RhythmTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> guide
        Phase.ANSWERING -> "${if (question.test == RhythmTest.MELODY) "음이 시작한 칸" else "소리가 난 칸"}을 모두 채우고 확인을 누르세요. 채운 칸을 다시 누르면 비워집니다."
        Phase.GRADED -> if (isCorrect) {
            "소리가 난 칸을 모두 맞혔습니다.\n${question.feature.description}"
        } else {
            "$missedCellsText\n${question.feature.description}\n풀이는 채운 리듬을 먼저, 정답을 나중에 들려줍니다."
        }
    }

private val RhythmTestUiState.guide: String
    get() {
        val beatCells = "한 박은 ${if (question.cellsPerBeat == 4) "네" else "두"} 칸입니다."
        return when (question.test) {
            RhythmTest.DRUMS -> {
                val sounds = if (question.lines.size > 1) {
                    "탁 하는 스네어와 쿵 하는 킥이 울린 칸을 줄마다 채웁니다."
                } else {
                    "스네어가 울린 칸을 채웁니다."
                }
                "메트로놈이 네 번 울린 뒤 드럼으로 리듬 한 마디가 나옵니다. 메트로놈은 박을 알려 줄 뿐 답이 아닙니다.\n$beatCells $sounds"
            }

            RhythmTest.MELODY ->
                "하이햇이 네 번 울린 뒤 멜로디 한 마디가 나옵니다. 하이햇은 박을 알려 줄 뿐 답이 아닙니다.\n" +
                    "$beatCells 음의 높이는 묻지 않습니다. 음이 시작한 칸을 채웁니다."
        }
    }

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
