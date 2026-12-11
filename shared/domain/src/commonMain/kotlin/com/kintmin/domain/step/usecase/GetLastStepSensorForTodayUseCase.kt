package com.kintmin.domain.step.usecase

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.step.model.LastStepSensor
import com.kintmin.domain.step.repository.StepRepository
import kotlinx.coroutines.flow.first

class GetLastStepSensorForTodayUseCase constructor(
    private val stepRepository: StepRepository,
) {

    /** 저장소를 읽을 수 없으면 기준값이 없는 것으로 본다 — null 은 이미 "오늘 값이 없다" 다. */
    suspend operator fun invoke(today: String): LastStepSensor? {
        return suspendRunCatching {
            stepRepository.getLastStepSensorForToday(today).first()?.let {
                LastStepSensor(stepSensor = it, slotStartMillis = stepRepository.getLastStepSensorSlotMillis().first())
            }
        }.getOrNull()
    }
}
