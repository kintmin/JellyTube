package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

class RecordPassedTrainingUseCase constructor(
    private val passedTrainingRepository: PassedTrainingRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(passedTraining: PassedTraining) {
        passedTrainingRepository.insert(passedTraining)
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.EAR_TRAINING, "마친 트레이닝을 기록하지 못함: ${passedTraining.task}", it)) }
    }
}
