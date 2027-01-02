package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.ear_training.model.WrongAnswerNote
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import com.kintmin.domain.ear_training.rule.wrongAnswerNoteOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.TimeZone

class FetchWrongAnswerNoteFlowUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
    private val passedTrainingRepository: PassedTrainingRepository,
) {
    operator fun invoke(): Flow<WrongAnswerNote> = combine(
        answeredQuestionRepository.getWrongAnswerListFlow(),
        passedTrainingRepository.getPassedTrainingListFlow(),
        // 오래 쉬고 돌아와도 짝마다 마지막으로 답한 것은 보여야 해서 기간을 자르지 않는다.
        answeredQuestionRepository.getChoiceAnswerListFlow(sinceMillis = 0),
    ) { wrongAnswers, passedTrainings, choiceAnswers ->
        val timeZone = TimeZone.currentSystemDefault()
        wrongAnswerNoteOf(wrongAnswers, passedTrainings, choiceAnswers, todayLocalDate(timeZone), timeZone)
    }.flowOn(Dispatchers.Default)
}
