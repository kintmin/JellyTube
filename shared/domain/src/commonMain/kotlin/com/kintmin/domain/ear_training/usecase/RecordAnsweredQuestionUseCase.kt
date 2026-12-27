package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

class RecordAnsweredQuestionUseCase constructor(
    private val answeredQuestionRepository: AnsweredQuestionRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(question: AnsweredQuestion) {
        answeredQuestionRepository.insert(question).onFailure {
            appLog.sendErrorLog(ErrorLog(LogTag.EAR_TRAINING, "답한 문제를 기록하지 못함: ${question.lesson ?: question.soundKind}", it))
        }
    }
}
