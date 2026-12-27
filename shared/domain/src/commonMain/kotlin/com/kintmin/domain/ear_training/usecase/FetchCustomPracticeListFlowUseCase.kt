package com.kintmin.domain.ear_training.usecase

import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.repository.CustomPracticeRepository
import kotlinx.coroutines.flow.Flow

/** 직접 만든 연습을 만든 차례로. */
class FetchCustomPracticeListFlowUseCase constructor(
    private val customPracticeRepository: CustomPracticeRepository,
) {
    operator fun invoke(): Flow<List<CustomPractice>> = customPracticeRepository.getCustomPracticeListFlow()
}
