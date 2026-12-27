package com.kintmin.presentation.ui.ear_training.progression_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.ProgressionQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.PROGRESSION_LENGTH
import com.kintmin.domain.ear_training.rule.nextProgressionQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerSlot
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

/** [chosenChords] 의 비운 칸은 null 이다. */
data class ProgressionTestUiState(
    val level: EarTestLevel,
    val question: ProgressionQuestion,
    override val phase: Phase = Phase.READY,
    val chosenChords: List<ProgressionChord?> = EMPTY_CHORDS,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = question.tonality

    override val isCorrect: Boolean get() = chosenChords == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || null !in chosenChords

    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE, EarTestPart.QUESTION)
            Phase.GRADED -> listOf(EarTestPart.WHOLE, EarTestPart.SOLUTION)
        }

    val hitCount: Int get() = chosenChords.zip(question.answer).count { (chosen, answer) -> chosen == answer }

    /** 다음에 누른 화음이 들어갈 칸. */
    val nextSlot: Int? get() = chosenChords.indexOf(null).takeIf { phase == Phase.ANSWERING && it >= 0 }

    val slots: List<AnswerSlot<ProgressionChord>>
        get() = chosenChords.mapIndexed { index, chord ->
            AnswerSlot(choice = chord, isNext = index == nextSlot, answer = question.answer[index].takeIf { phase == Phase.GRADED })
        }

    companion object {
        val EMPTY_CHORDS: List<ProgressionChord?> = List(PROGRESSION_LENGTH) { null }

        fun of(level: EarTestLevel, tonality: Tonality = Tonality.MAJOR) =
            ProgressionTestUiState(level, nextProgressionQuestion(level, tonality, previous = null))
    }
}
