package com.kintmin.domain.step_count.usecase

import com.kintmin.domain.step_count.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog

class GetStepCountUseCase constructor(
    private val stepRepository: StepRepository,
    private val calculateStepCountUseCase: CalculateStepCountUseCase,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(date: String): Int {
        val steps = stepRepository.getStepDataListByDate(date)
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "걸음 기록 읽기 실패: $date", it)) }
            .getOrDefault(emptyList())
            .map { it.stepSensor }
        return calculateStepCountUseCase(steps)
    }
}
