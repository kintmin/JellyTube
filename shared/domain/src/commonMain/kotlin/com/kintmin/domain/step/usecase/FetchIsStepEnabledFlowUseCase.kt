package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.repository.StepRepository
import kotlinx.coroutines.flow.Flow

class FetchIsStepEnabledFlowUseCase constructor(
    private val stepRepository: StepRepository,
) {
    operator fun invoke(): Flow<Boolean> {
        return stepRepository.getIsStepEnabledFlow()
    }
}
