package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import kotlinx.coroutines.flow.Flow

class FetchMelodyProjectIdByAudioMediaIdFlowUseCase constructor(
    private val melodyProjectRepository: MelodyProjectRepository,
) {
    operator fun invoke(): Flow<Map<Int, Int>> = melodyProjectRepository.observeProjectIdByAudioMediaId()
}
