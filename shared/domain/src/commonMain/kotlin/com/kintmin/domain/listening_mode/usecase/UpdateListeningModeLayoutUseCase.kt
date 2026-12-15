package com.kintmin.domain.listening_mode.usecase

import com.kintmin.domain.listening_mode.model.ListeningModeLayout
import com.kintmin.domain.listening_mode.repository.ListeningModeRepository

class UpdateListeningModeLayoutUseCase constructor(
    private val listeningModeRepository: ListeningModeRepository,
) {
    suspend operator fun invoke(value: ListeningModeLayout): Result<Unit> {
        return listeningModeRepository.updateListeningModeLayout(value)
    }
}
