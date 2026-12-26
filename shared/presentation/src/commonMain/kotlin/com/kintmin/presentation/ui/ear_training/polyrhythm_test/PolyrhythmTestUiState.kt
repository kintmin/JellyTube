package com.kintmin.presentation.ui.ear_training.polyrhythm_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Polyrhythm
import com.kintmin.domain.ear_training.model.PolyrhythmQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextPolyrhythmQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

data class PolyrhythmTestUiState(
    val level: EarTestLevel,
    val question: PolyrhythmQuestion,
    override val phase: Phase = Phase.READY,
    val chosen: Polyrhythm? = null,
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

    /** 풀이에서 막 울린 소리. */
    val pulse: EarTestStep.Pulse? get() = sounding?.step as? EarTestStep.Pulse

    /** 풀이의 토막. 틀렸으면 고른 답과 정답이 덧붙는다. */
    val solutionLabels: List<String>
        get() = listOf("높은 소리", "낮은 소리", "함께") + if (isCorrect) emptyList() else listOf(CHOSEN_LABEL, "정답")

    /** 그림으로 펼 리듬. 고른 답이 울리는 동안만 고른 답이다. */
    val shownPolyrhythm: Polyrhythm
        get() = chosen?.takeIf { pulse?.section == solutionLabels.indexOf(CHOSEN_LABEL) } ?: question.answer

    fun markOf(polyrhythm: Polyrhythm): AnswerMark = when {
        phase != Phase.GRADED -> if (polyrhythm == chosen) AnswerMark.CHOSEN else AnswerMark.IDLE
        polyrhythm == question.answer -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        polyrhythm == chosen -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        private const val CHOSEN_LABEL = "고른 답"

        fun of(level: EarTestLevel) = PolyrhythmTestUiState(level, nextPolyrhythmQuestion(level, previous = null))
    }
}
