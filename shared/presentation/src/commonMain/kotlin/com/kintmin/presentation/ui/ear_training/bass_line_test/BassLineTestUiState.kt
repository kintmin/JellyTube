package com.kintmin.presentation.ui.ear_training.bass_line_test

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.rule.BASS_LINE_KEYS
import com.kintmin.domain.ear_training.rule.BASS_LINE_LENGTH
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import com.kintmin.presentation.ui.ear_training.common.PianoKeyState

/** 건반은 도에서 센 반음 수(0~11)로 부른다. [chosenKeys] 의 비운 칸은 null 이다. */
data class BassLineTestUiState(
    val question: BassLineQuestion,
    override val phase: Phase = Phase.READY,
    val chosenKeys: List<Int?> = EMPTY_KEYS,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val hasLeadIn: Boolean get() = true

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

    val slots: List<AnswerSlot>
        get() = chosenKeys.mapIndexed { index, key ->
            AnswerSlot(key = key, isNext = index == nextSlot, answer = question.answer[index].takeIf { phase == Phase.GRADED })
        }

    fun keyStateOf(key: Int): PianoKeyState = if (key in BASS_LINE_KEYS) PianoKeyState.IDLE else PianoKeyState.EXCLUDED

    /** [answer] 는 채점하기 전이면 null 이다. */
    data class AnswerSlot(val key: Int?, val isNext: Boolean = false, val answer: Int? = null)

    companion object {
        val EMPTY_KEYS: List<Int?> = List(BASS_LINE_LENGTH) { null }
    }
}
