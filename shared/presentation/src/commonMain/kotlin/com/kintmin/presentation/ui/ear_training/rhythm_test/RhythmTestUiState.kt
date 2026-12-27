package com.kintmin.presentation.ui.ear_training.rhythm_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmQuestion
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import com.kintmin.presentation.ui.ear_training.common.soundingCells

data class RhythmTestUiState(
    val level: EarTestLevel,
    val question: RhythmQuestion,
    override val phase: Phase = Phase.READY,
    val chosenHits: Set<RhythmHit> = emptySet(),
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = null

    override val isCorrect: Boolean get() = chosenHits == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosenHits.isNotEmpty()

    /** 다 맞혔으면 견줘 들을 것이 없다. */
    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE)
            Phase.GRADED -> listOfNotNull(EarTestPart.WHOLE, EarTestPart.SOLUTION.takeIf { !isCorrect })
        }

    val soundingCells: IntRange? get() = soundingCells(level, question.cellsPerBeat, question.cellCount)

    fun markOf(hit: RhythmHit): AnswerMark = when {
        phase != Phase.GRADED -> if (hit in chosenHits) AnswerMark.CHOSEN else AnswerMark.IDLE
        hit in question.answer -> if (hit in chosenHits) AnswerMark.HIT else AnswerMark.MISSED
        hit in chosenHits -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(test: RhythmTest, level: EarTestLevel) = RhythmTestUiState(level, nextRhythmQuestion(test, level, previous = null))
    }
}
