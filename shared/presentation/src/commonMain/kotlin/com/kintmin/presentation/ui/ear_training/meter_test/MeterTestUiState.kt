package com.kintmin.presentation.ui.ear_training.meter_test

import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MeterQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextMeterQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

data class MeterTestUiState(
    val level: EarTestLevel,
    val question: MeterQuestion,
    override val phase: Phase = Phase.READY,
    val chosen: Meter? = null,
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

    fun markOf(meter: Meter): AnswerMark = when {
        phase != Phase.GRADED -> if (meter == chosen) AnswerMark.CHOSEN else AnswerMark.IDLE
        meter == question.answer -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        meter == chosen -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(level: EarTestLevel) = MeterTestUiState(level, nextMeterQuestion(level, previous = null))
    }
}
