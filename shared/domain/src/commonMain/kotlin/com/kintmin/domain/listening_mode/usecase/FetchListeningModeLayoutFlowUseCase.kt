package com.kintmin.domain.listening_mode.usecase

import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.repository.ListeningModeRepository
import kotlinx.coroutines.flow.Flow

class FetchListeningModeLayoutFlowUseCase constructor(
    private val listeningModeRepository: ListeningModeRepository,
) {
    operator fun invoke(): Flow<ListeningModeLayout> {
        return listeningModeRepository.getListeningModeLayoutFlow()
    }
}
