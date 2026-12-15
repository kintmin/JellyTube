package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.step_count.model.StepData
import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

class BackupStepSensorUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(stepSensor: Long, rawCreatedTime: Long): Result<Unit> {
        return stepRepository.insertStepSensor(
            StepData(rawCreatedTime = rawCreatedTime, stepSensor = stepSensor),
        ).onFailure { appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "걸음 구간 저장 실패: $rawCreatedTime", it)) }
    }
}
