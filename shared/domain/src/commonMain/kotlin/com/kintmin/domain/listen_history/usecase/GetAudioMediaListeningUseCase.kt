package com.kintmin.domain.listen_history.usecase

import com.kintmin.domain.listen_history.model.AudioMediaListening
import com.kintmin.domain.listen_history.repository.ListenHistoryRepository
import kotlinx.coroutines.flow.Flow

class GetAudioMediaListeningUseCase constructor(
    private val listenHistoryRepository: ListenHistoryRepository,
) {

    operator fun invoke(audioMediaId: Int): Flow<AudioMediaListening> =
        listenHistoryRepository.getAudioMediaListeningFlow(audioMediaId)
}
