package com.kintmin.presentation.ui.ear_training.absolute_pitch

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.absolutePitchQuestions
import com.kintmin.domain.ear_training.rule.isSemitoneApart
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

/** [answers] 는 문제의 차례대로 고른 건반이다. 맞았는지는 끝나고 알린다. 하나라도 알려 주면 그 음에서 거리를 재어 나머지를 맞힌다. */
data class AbsolutePitchUiState(
    val questions: List<PitchQuestion> = absolutePitchQuestions(),
    val isStarted: Boolean = false,
    val answers: List<Int> = emptyList(),
    val chosenKey: Int? = null,
    override val sounding: Sounding? = null,
) : EarTestUiState {

    val isFinished: Boolean get() = answers.size == questions.size

    private val gradedAnswers: List<Pair<Int, Int>> get() = questions.map { it.answer.single() }.zip(answers)
    val hitCount: Int get() = gradedAnswers.count { (answer, chosen) -> answer == chosen }
    val nearMissCount: Int get() = gradedAnswers.count { (answer, chosen) -> isSemitoneApart(answer, chosen) }

    override val phase: Phase get() = if (isStarted) Phase.ANSWERING else Phase.READY
    override val isCorrect: Boolean get() = false
    override val canProceed: Boolean get() = !isStarted || chosenKey != null
    override val leadInTonality: Tonality? get() = null
    override val parts: List<EarTestPart> get() = if (isStarted) listOf(EarTestPart.WHOLE) else emptyList()
    override val gradedCount: Int get() = 0
    override val correctCount: Int get() = 0

    fun keyStateOf(key: Int): AnswerMark = if (key == chosenKey) AnswerMark.CHOSEN else AnswerMark.IDLE
}
