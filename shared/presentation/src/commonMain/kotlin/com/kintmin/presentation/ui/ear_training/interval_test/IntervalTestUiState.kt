package com.kintmin.presentation.ui.ear_training.interval_test

import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.IntervalQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextIntervalQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

data class IntervalTestUiState(
    val level: EarTestLevel,
    val question: IntervalQuestion,
    override val phase: Phase = Phase.READY,
    val chosen: EarInterval? = null,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = null

    override val isCorrect: Boolean get() = chosen == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosen != null

    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE)
            Phase.GRADED -> listOf(EarTestPart.WHOLE, EarTestPart.SOLUTION)
        }

    fun markOf(interval: EarInterval): AnswerMark = when {
        phase != Phase.GRADED -> if (interval == chosen) AnswerMark.CHOSEN else AnswerMark.IDLE
        interval == question.answer -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        interval == chosen -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(level: EarTestLevel) = IntervalTestUiState(level, nextIntervalQuestion(level, previous = null))
    }
}
