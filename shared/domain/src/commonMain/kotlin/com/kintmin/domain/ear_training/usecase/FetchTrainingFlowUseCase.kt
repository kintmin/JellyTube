package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import com.kintmin.domain.ear_training.rule.confusedPairsOf
import com.kintmin.domain.ear_training.rule.dailyTasksOf
import com.kintmin.domain.ear_training.rule.lessonProgressesOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.TimeZone

/** 답한 기록과 기준을 넘긴 기록에서 셈한 지금의 트레이닝. */
class FetchTrainingFlowUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
    private val passedTrainingRepository: PassedTrainingRepository,
) {
    operator fun invoke(): Flow<Training> = combine(
        answeredQuestionRepository.getAnsweredSessionListFlow(),
        answeredQuestionRepository.getWrongAnswerListFlow(),
        passedTrainingRepository.getPassedTrainingListFlow(),
    ) { sessions, wrongAnswers, passedTrainings ->
        val timeZone = TimeZone.currentSystemDefault()
        val today = todayLocalDate(timeZone)
        val progresses = lessonProgressesOf(passedTrainings, today, timeZone)
        val confusedPairs = confusedPairsOf(wrongAnswers, passedTrainings, timeZone)
        Training(progresses, confusedPairs, dailyTasksOf(progresses, confusedPairs, sessions, today, timeZone))
    }
}
