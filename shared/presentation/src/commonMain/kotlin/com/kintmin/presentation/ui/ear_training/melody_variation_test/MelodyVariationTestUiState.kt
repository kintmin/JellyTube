package com.kintmin.presentation.ui.ear_training.melody_variation_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.MelodyVariationQuestion
import com.kintmin.domain.ear_training.model.Motif
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.motifWith
import com.kintmin.domain.ear_training.rule.nextMelodyVariationQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

/** [heardVariation] 은 채점한 뒤 눌러 들은 보기다. 그림이 들리는 것과 어긋나지 않게 한다. */
data class MelodyVariationTestUiState(
    val level: EarTestLevel,
    val question: MelodyVariationQuestion,
    override val phase: Phase = Phase.READY,
    val chosenAnswers: Set<MelodyVariation> = emptySet(),
    val heardVariation: MelodyVariation? = null,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = null

    override val isCorrect: Boolean get() = chosenAnswers == question.answer

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosenAnswers.isNotEmpty()

    /** 하나만 바뀌었으면 하나씩 더해 가는 풀이가 문제와 같다. */
    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE)
            Phase.GRADED -> listOfNotNull(EarTestPart.WHOLE, EarTestPart.SOLUTION.takeIf { question.answer.size > 1 })
        }

    /** 처음 멜로디와 겹쳐 보여 줄 멜로디. 채점하기 전에 보이면 듣지 않고도 맞힌다. */
    val comparedMotif: Motif?
        get() = if (phase == Phase.GRADED) question.motifWith(heardVariation?.let { setOf(it) } ?: question.answer) else null

    fun markOf(answer: MelodyVariation): AnswerMark = when {
        phase != Phase.GRADED -> if (answer in chosenAnswers) AnswerMark.CHOSEN else AnswerMark.IDLE
        answer in question.answer -> if (answer in chosenAnswers) AnswerMark.HIT else AnswerMark.MISSED
        answer in chosenAnswers -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }

    companion object {
        fun of(level: EarTestLevel) = MelodyVariationTestUiState(level, nextMelodyVariationQuestion(level, previous = null))
    }
}
