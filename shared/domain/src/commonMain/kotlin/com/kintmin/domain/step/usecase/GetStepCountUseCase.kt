package com.kintmin.domain.step.usecase

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.step.repository.StepRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.TimeZone

class GetStepCountUseCase constructor(
    private val stepRepository: StepRepository,
    private val calculateStepCountUseCase: CalculateStepCountUseCase,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(date: String): Int {
        // 설정 저장소를 읽을 수 없으면 기준값 없이 DB 기록만으로 센다. 아래 DB 읽기와 같은 태도다.
        val lastStepSensor = suspendRunCatching {
            stepRepository.getLastStepSensorForToday(date).firstOrNull()
        }.getOrNull()
        val records = stepRepository.getStepDataListByDate(date)
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.STEP_COUNT, "걸음 기록 읽기 실패: $date", it)) }
            .getOrDefault(emptyList())
        val steps = records.map { it.stepSensor }
        val resultStepList = lastStepSensor
            ?.takeUnless { it.isBehind(records, TimeZone.currentSystemDefault()) }
            ?.let { steps + it.stepSensor }
            ?: steps
        return calculateStepCountUseCase(resultStepList)
    }
}