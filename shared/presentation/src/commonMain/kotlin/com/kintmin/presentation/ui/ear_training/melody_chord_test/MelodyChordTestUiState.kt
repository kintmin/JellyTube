package com.kintmin.presentation.ui.ear_training.melody_chord_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.domain.ear_training.model.MelodyChordQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextMelodyChordQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

data class MelodyChordTestUiState(
    val level: EarTestLevel,
    val question: MelodyChordQuestion,
    override val phase: Phase = Phase.READY,
    val chosenAnswer: MelodyChordAnswer? = null,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = Tonality.MAJOR.takeIf { question.asksRole }

    override val isCorrect: Boolean get() = chosenAnswer == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosenAnswer != null

    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOfNotNull(EarTestPart.WHOLE, EarTestPart.QUESTION.takeIf { question.asksRole })
            Phase.GRADED -> listOf(if (question.asksRole) EarTestPart.QUESTION else EarTestPart.WHOLE, EarTestPart.SOLUTION)
        }

    fun markOf(answer: MelodyChordAnswer): AnswerMark = when {
        phase != Phase.GRADED -> if (answer == chosenAnswer) AnswerMark.CHOSEN else AnswerMark.IDLE
        answer == question.answer -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        answer == chosenAnswer -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(level: EarTestLevel) = MelodyChordTestUiState(level, nextMelodyChordQuestion(level, previous = null))
    }
}
