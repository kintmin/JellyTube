package com.kintmin.presentation.ui.ear_training.melody_dictation_test

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BAR
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion.Companion.CELLS_PER_BEAT
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextMelodyDictationQuestion
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import com.kintmin.presentation.ui.ear_training.common.soundingCells

/** [chosen] 은 찍은 음이고 처음부터 놓인 음도 든다. 칸마다 으뜸음에서 센 음계의 칸 수다. */
data class MelodyDictationTestUiState(
    val level: EarTestLevel,
    val question: MelodyDictationQuestion,
    val bar: Int = 0,
    override val phase: Phase = Phase.READY,
    val chosen: Map<Int, Int> = question.given,
    override val sounding: Sounding? = null,
    override val gradedCount: Int = 0,
    override val correctCount: Int = 0,
) : EarTestUiState {

    override val leadInTonality: Tonality? get() = question.tonality

    override val isCorrect: Boolean get() = chosen == question.answer

    /** 아직 음이 하나도 없는 마디. 문제의 모든 마디에 음이 있다. */
    val emptyBars: List<Int> get() = (0 until question.barCount).filter { bar -> chosen.keys.none { it / CELLS_PER_BAR == bar } }

    /** 박자를 알려 준 문제에서 아직 찍지 않은 음의 수. */
    val unplacedCount: Int get() = if (question.isRhythmGiven) question.answer.size - chosen.size else 0

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || (emptyBars.isEmpty() && unplacedCount == 0)

    /** 다 맞혔으면 견줘 들을 것이 없다. */
    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOf(EarTestPart.WHOLE, EarTestPart.QUESTION)
            Phase.GRADED -> listOfNotNull(EarTestPart.QUESTION, EarTestPart.SOLUTION.takeIf { !isCorrect })
        }

    /** 처음부터 놓인 음은 맞힌 것이 아니다. */
    val askedCount: Int get() = question.answer.size - question.given.size
    val rhythmHitCount: Int get() = chosen.keys.count { it in question.answer }
    val pitchHitCount: Int get() = (chosen - question.given.keys).count { (cell, step) -> question.answer[cell] == step }
    val extraCount: Int get() = chosen.keys.count { it !in question.answer }

    val soundingCells: IntRange? get() = soundingCells(level, CELLS_PER_BEAT, CELLS_PER_BAR)

    /** 시작하기 전에 보이면 듣기 전에 답의 일부를 안다. */
    fun canPlaceAt(cell: Int): Boolean = phase == Phase.ANSWERING && question.canPlaceAt(cell)

    /** 음이 시작하지 않는다고 알려 준 칸이다. */
    fun isClosed(cell: Int): Boolean = phase != Phase.READY && question.isRhythmGiven && cell !in question.answer

    fun markOf(cell: Int, step: Int): AnswerMark {
        val isChosen = chosen[cell] == step
        return when {
            phase == Phase.READY -> AnswerMark.IDLE
            phase == Phase.ANSWERING -> if (isChosen) AnswerMark.CHOSEN else AnswerMark.IDLE
            question.answer[cell] == step -> if (isChosen) AnswerMark.HIT else AnswerMark.MISSED
            isChosen -> AnswerMark.WRONG
            else -> AnswerMark.IDLE
        }
    }

    fun isBarCorrect(bar: Int): Boolean {
        fun Map<Int, Int>.inBar() = filterKeys { it / CELLS_PER_BAR == bar }
        return chosen.inBar() == question.answer.inBar()
    }

    companion object {
        fun of(level: EarTestLevel, tonality: Tonality = Tonality.MAJOR) =
            MelodyDictationTestUiState(level, nextMelodyDictationQuestion(level, tonality, previous = null))
    }
}
