package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.common.AnswerMark
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding

/** 보기 하나를 고르는 문제. 보기는 놓인 차례로 부른다. 보기를 난이도가 아니라 과의 [questions] 가 정한다. */
data class ChoiceTestUiState(
    val questions: LessonQuestions,
    val question: ChoiceQuestion,
    override val phase: Phase = Phase.READY,
    val chosen: Int? = null,
    override val sounding: Sounding? = null,
) : EarTestUiState {

    /** 맞힌 수는 [TrainingRunUiState.stepResults] 가 센다. */
    override val gradedCount: Int get() = 0
    override val correctCount: Int get() = 0

    /** 세 화음의 끝맺음은 첫 화음이 으뜸화음이라 따로 알려 주지 않는다. */
    override val leadInTonality: Tonality? get() = (questions as? LessonQuestions.Cadences)?.tonality

    override val isCorrect: Boolean get() = chosen == question.answerIndex

    override val canProceed: Boolean get() = phase != Phase.ANSWERING || chosen != null

    /** 맞혔으면 견줘 들을 것이 없다. */
    override val parts: List<EarTestPart>
        get() = when (phase) {
            Phase.READY -> emptyList()
            Phase.ANSWERING -> listOfNotNull(EarTestPart.WHOLE, EarTestPart.QUESTION.takeIf { leadInTonality != null })
            Phase.GRADED -> listOfNotNull(
                if (leadInTonality == null) EarTestPart.WHOLE else EarTestPart.QUESTION,
                EarTestPart.SOLUTION.takeIf { !isCorrect },
            )
        }

    /** 두 화음을 견주는 문제는 문제 안에서 보기가 차례로 울리고, 박자는 함께 세는 박으로 안다. */
    val soundingChoice: Int?
        get() = when (val step = sounding?.step) {
            is EarTestStep.Choice -> step.index
            is EarTestStep.Chord -> step.order.takeIf { question is ChoiceQuestion.MelodyChords }
            is EarTestStep.NoteOverChord -> step.chordOrder
            else -> sounding?.countedBeat?.let { (question as? ChoiceQuestion.Meters)?.choices?.indexOf(it.meter) }
        }

    fun markOf(index: Int): AnswerMark = when {
        phase != Phase.GRADED -> if (index == chosen) AnswerMark.CHOSEN else AnswerMark.IDLE
        index == question.answerIndex -> if (isCorrect) AnswerMark.HIT else AnswerMark.MISSED
        index == chosen -> AnswerMark.WRONG
        else -> AnswerMark.IDLE
    }
}
