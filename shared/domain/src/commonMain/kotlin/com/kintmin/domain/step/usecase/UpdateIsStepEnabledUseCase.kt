package com.kintmin.domain.step.usecase

import com.kintmin.domain.step.repository.StepRepository

class UpdateIsStepEnabledUseCase constructor(
    private val stepRepository: StepRepository,
) {
    suspend operator fun invoke(value: Boolean): Result<Unit> {
        return stepRepository.updateIsStepEnabled(value)
    }
}
