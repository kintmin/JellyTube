package com.kintmin.presentation.ui.ear_training.bass_line_test

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.BASS_LINE_LENGTH
import com.kintmin.domain.ear_training.rule.bassLineKeys
import com.kintmin.domain.ear_training.rule.nextBassLineQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.AnswerSlot
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

/** 건반은 도에서 센 반음 수(0~11)로 부른다. [chosenKeys] 의 비운 칸은 null 이다. */
data class BassLineTestUiState(
    val question: BassLineQuestion,
    override val phase: Phase = Phase.READY,
    val chosenKeys: List<Int?> = EMPTY_KEYS,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = question.tonality

    override val isCorrect: Boolean get() = chosenKeys == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || null !in chosenKeys

    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE, EarTestPart.QUESTION)
            Phase.GRADED -> listOf(EarTestPart.WHOLE, EarTestPart.SOLUTION)
        }

    val hitCount: Int get() = chosenKeys.zip(question.answer).count { (chosen, answer) -> chosen == answer }

    /** 다음에 누른 건반이 들어갈 칸. */
    val nextSlot: Int? get() = chosenKeys.indexOf(null).takeIf { phase == Phase.ANSWERING && it >= 0 }

    val slots: List<AnswerSlot<Int>>
        get() = chosenKeys.mapIndexed { index, key ->
            AnswerSlot(choice = key, isNext = index == nextSlot, answer = question.answer[index].takeIf { phase == Phase.GRADED })
        }

    fun keyStateOf(key: Int): AnswerMark = if (key in question.tonality.bassLineKeys) AnswerMark.IDLE else AnswerMark.EXCLUDED

    companion object {
        val EMPTY_KEYS: List<Int?> = List(BASS_LINE_LENGTH) { null }

        fun of(tonality: Tonality) = BassLineTestUiState(nextBassLineQuestion(tonality, previous = null))
    }
}
