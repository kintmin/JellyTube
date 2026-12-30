package com.kintmin.presentation.ui.ear_training.pitch_test

import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.common.tonicTitleIn
import com.kintmin.presentation.ui.ear_training.keyboardGuide
import com.kintmin.presentation.ui.ear_training.summary

internal val PitchTestUiState.steps: ListeningSteps
    get() = ListeningSteps(
        labels = listOf(TONIC_CHORDS_LABEL, question.tonality.tonicName, if (test.isChord) "맞힐 화음" else "맞힐 음"),
        current = when (questionStep) {
            EarTestStep.TonicChords -> 0
            EarTestStep.Tonic -> 1
            EarTestStep.Asked -> 2
            else -> null
        },
    )

internal val PitchTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "잘 들어 보세요"
        Phase.ANSWERING -> tonicTitleIn(question.tonality) ?: when {
            test.isChord -> "어떤 음들이 울렸나요?"
            else -> "어떤 음이었나요?"
        }

        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

internal val PitchTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> "${test.summary}.\n${question.tonality.keyboardGuide}"
        Phase.ANSWERING -> {
            val count = if (test.isChord) "음 ${test.noteCount}개 중 ${chosenKeys.size}개를 골랐습니다. 다시 누르면 빠집니다.\n" else ""
            "${count}건반 소리는 답을 확인한 뒤에 납니다."
        }

        Phase.GRADED -> {
            val result = if (isCorrect) {
                "정답: ${namesOf(question.answer)}"
            } else {
                "정답: ${namesOf(question.answer)}\n고른 답: ${namesOf(chosenKeys)}"
            }
            "$result\n건반을 눌러 소리를 견줘 보세요."
        }
    }

private fun PitchTestUiState.namesOf(keys: Set<Int>): String = keys.sorted().joinToString { question.tonality.nameOf(it) }
