package com.kintmin.presentation.ui.ear_training.common.question

import com.kintmin.domain.ear_training.rule.keysIn

/** 보기나 건반 하나로 답하는 문제에서 맞거나 틀리게 답하려면 누를 것. */
internal fun AskedQuestion.pickOneAnswer(isCorrect: Boolean): AnswerIntent = if (this is AskedQuestion.Pitch) {
    val answer = state.question.answer.single()
    AnswerIntent.OnClickKey(if (isCorrect) answer else state.test.keysIn(state.question.tonality).first { it != answer })
} else {
    val question = (this as AskedQuestion.Choice).state.question
    AnswerIntent.OnClickChoice(question.choiceNames.indices.first { (it == question.answerIndex) == isCorrect })
}
