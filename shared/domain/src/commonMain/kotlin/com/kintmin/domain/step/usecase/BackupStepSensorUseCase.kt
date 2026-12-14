package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.model.StepData
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

class BackupStepSensorUseCase constructor(
    private val stepRepository: StepRepository,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(stepSensor: Long, rawCreatedTime: Long, timeZoneId: String? = null): Result<Unit> {
        return stepRepository.insertStepSensor(
            StepData(rawCreatedTime = rawCreatedTime, stepSensor = stepSensor, timeZoneId = timeZoneId),
        ).onFailure { appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "걸음 구간 저장 실패: $rawCreatedTime", it)) }
    }
}
