package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.repository.CustomPracticeRepository

class DeleteCustomPracticeUseCase constructor(
    private val customPracticeRepository: CustomPracticeRepository,
) {
    suspend operator fun invoke(createdAtMillis: Long): Result<Unit> = customPracticeRepository.delete(createdAtMillis)
}
