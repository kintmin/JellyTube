package com.kintmin.presentation.ui.ear_training.cadence_test

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.CadenceQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextCadenceQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

data class CadenceTestUiState(
    val level: EarTestLevel,
    val question: CadenceQuestion,
    override val phase: Phase = Phase.READY,
    val chosenCadence: Cadence? = null,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = question.tonality

    override val isCorrect: Boolean get() = chosenCadence == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosenCadence != null

    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE, EarTestPart.QUESTION)
            Phase.GRADED -> listOf(EarTestPart.QUESTION, EarTestPart.SOLUTION)
        }

    fun markOf(cadence: Cadence): AnswerMark = when {
        phase != Phase.GRADED -> if (cadence == chosenCadence) AnswerMark.CHOSEN else AnswerMark.IDLE
        cadence == question.answer -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        cadence == chosenCadence -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(level: EarTestLevel, tonality: Tonality = Tonality.MAJOR) =
            CadenceTestUiState(level, nextCadenceQuestion(level, tonality, previous = null))
    }
}
