package com.kintmin.domain.step.usecase

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.step.repository.StepRepository
import kotlinx.coroutines.flow.first

class GetLastStepSensorSavedMillisUseCase constructor(
    private val stepRepository: StepRepository,
) {

    /** null 은 저장소를 읽을 수 없거나, 저장 시각을 남기기 전 버전의 값이다. */
    suspend operator fun invoke(): Long? {
        return suspendRunCatching { stepRepository.getLastStepSensorSavedMillis().first() }.getOrNull()
    }
}
