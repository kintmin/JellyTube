package com.kintmin.presentation.ui.ear_training.pitch_test

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.keysIn
import com.kintmin.domain.ear_training.rule.nextPitchQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

/** 건반은 도에서 센 반음 수(0~11)로 부른다. */
data class PitchTestUiState(
    val question: PitchQuestion,
    override val phase: Phase = Phase.READY,
    val chosenKeys: Set<Int> = emptySet(),
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {
    val test get() = question.test

    override val leadInTonality: Tonality? get() = question.tonality.takeIf { test.isRelative }

    override val isCorrect: Boolean get() = chosenKeys == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosenKeys.size == test.noteCount

    /** 절대 음감은 앞에 붙는 소리가 없어 문제만 따로 듣는 것이 처음부터 듣는 것과 같고, 한 음은 풀이도 같다. */
    override val parts: List<EarTestPart>
        get() = when {
            phase == Phase.READY -> emptyList()
            phase == Phase.GRADED && (test.isRelative || test.isChord) -> listOf(EarTestPart.WHOLE, EarTestPart.SOLUTION)
            test.isRelative -> listOf(EarTestPart.WHOLE, EarTestPart.QUESTION)
            else -> listOf(EarTestPart.WHOLE)
        }

    fun keyStateOf(key: Int): AnswerMark = when {
        key !in test.keysIn(question.tonality) -> AnswerMark.EXCLUDED
        phase != Phase.GRADED -> if (key in chosenKeys) AnswerMark.CHOSEN else AnswerMark.IDLE
        key in question.answer -> if (key in chosenKeys) AnswerMark.HIT else AnswerMark.MISSED
        key in chosenKeys -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(test: PitchTest, tonality: Tonality) = PitchTestUiState(nextPitchQuestion(test, tonality, previous = null))
    }
}
