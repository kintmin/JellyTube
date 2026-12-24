package com.kintmin.presentation.ui.ear_training.chord_kind_test

import com.kintmin.domain.ear_training.model.ChordKindQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextChordKindQuestion
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

data class ChordKindTestUiState(
    val level: EarTestLevel,
    val question: ChordKindQuestion,
    override val phase: Phase = Phase.READY,
    val chosenKind: ChordKind? = null,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = null

    override val isCorrect: Boolean get() = chosenKind == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosenKind != null

    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE)
            Phase.GRADED -> listOf(EarTestPart.WHOLE, EarTestPart.SOLUTION)
        }

    fun markOf(kind: ChordKind): AnswerMark = when {
        phase != Phase.GRADED -> if (kind == chosenKind) AnswerMark.CHOSEN else AnswerMark.IDLE
        kind == question.answer -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        kind == chosenKind -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(level: EarTestLevel) = ChordKindTestUiState(level, nextChordKindQuestion(level, previous = null))
    }
}
