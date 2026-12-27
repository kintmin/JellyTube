package com.kintmin.presentation.ui.ear_training.choice_exam_run

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.rule.choiceExamLessonsOf
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.answeredWith
import com.kintmin.presentation.ui.ear_training.common.question.nextAskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.updated
import kotlin.random.Random

/** 시험의 한 문제. [lesson] 은 이 문제를 낸 과다. */
data class ExamQuestion(val lesson: EarLesson, val asked: AskedQuestion)

/** [stage] 의 시험에 낼 문제. [seed] 가 같으면 문제도 같다. */
internal fun examQuestionsOf(stage: Int, seed: Int): List<ExamQuestion> {
    val random = Random(seed)
    var previous: AskedQuestion? = null
    return choiceExamLessonsOf(stage).map { lesson ->
        ExamQuestion(lesson, nextAskedQuestion(lesson.questions, previous, random).also { previous = it })
    }
}

/** 고른 답을 수 하나로 나타낸 것. 시험에는 보기나 건반 하나로 답하는 문제만 나온다. */
internal val ExamQuestion.chosenNumber: Int
    get() = when (asked) {
        is AskedQuestion.Pitch -> asked.state.chosenKeys.single()
        else -> checkNotNull((asked as AskedQuestion.Choice).state.chosen)
    }

/** [chosenNumber] 가 [number] 가 되게 답한 문제. */
internal fun ExamQuestion.answeredWith(number: Int): ExamQuestion {
    val answer = if (asked is AskedQuestion.Pitch) AnswerIntent.OnClickKey(number) else AnswerIntent.OnClickChoice(number)
    return copy(asked = asked.updated(phase = Phase.ANSWERING).answeredWith(answer))
}
