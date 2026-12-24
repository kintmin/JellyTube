package com.kintmin.presentation.ui.ear_training.pitch_test

import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTestPart
import com.kintmin.domain.ear_training.rule.keys

/** 건반은 도에서 센 반음 수(0~11)로 부른다. */
data class PitchTestUiState(
    val question: PitchQuestion,
    val phase: Phase = Phase.READY,
    val chosenKeys: Set<Int> = emptySet(),
    val sounding: Sounding? = null,
    val gradedCount: Int = 0,
    val correctCount: Int = 0,
) {
    val test get() = question.test

    val isCorrect: Boolean get() = chosenKeys == question.answer

    val canProceed: Boolean get() = phase != Phase.ANSWERING || chosenKeys.size == test.noteCount

    /** 절대 음감은 앞에 붙는 소리가 없어 문제만 따로 듣는 것이 처음부터 듣는 것과 같고, 한 음은 풀이도 같다. */
    val parts: List<PitchTestPart>
        get() = when {
            phase == Phase.READY -> emptyList()
            phase == Phase.GRADED && (test.isRelative || test.isChord) -> listOf(PitchTestPart.WHOLE, PitchTestPart.SOLUTION)
            test.isRelative -> listOf(PitchTestPart.WHOLE, PitchTestPart.QUESTION)
            else -> listOf(PitchTestPart.WHOLE)
        }

    fun keyStateOf(key: Int): KeyState = when {
        key !in test.keys -> KeyState.EXCLUDED
        phase != Phase.GRADED -> if (key in chosenKeys) KeyState.CHOSEN else KeyState.IDLE
        key in question.answer -> if (key in chosenKeys) KeyState.HIT else KeyState.MISSED
        key in chosenKeys -> KeyState.WRONG
        else -> KeyState.IDLE
    }

    enum class Phase {
        /** 첫 문제를 아직 들려주지 않았다. */
        READY,
        ANSWERING,
        GRADED,
    }

    enum class KeyState { IDLE, CHOSEN, HIT, MISSED, WRONG, EXCLUDED }

    data class Sounding(val part: PitchTestPart, val isLeadIn: Boolean)
}
