package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.repository.CustomPracticeRepository

/** 만든 시각이 같은 연습이 있으면 고쳐 쓴다. */
class SaveCustomPracticeUseCase constructor(
    private val customPracticeRepository: CustomPracticeRepository,
) {
    suspend operator fun invoke(practice: CustomPractice): Result<Unit> = customPracticeRepository.save(practice)
}
