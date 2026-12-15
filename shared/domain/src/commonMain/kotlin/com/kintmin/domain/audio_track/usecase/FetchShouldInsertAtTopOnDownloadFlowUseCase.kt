package com.kintmin.domain.audio_track.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import kotlinx.coroutines.flow.Flow

class FetchShouldInsertAtTopOnDownloadFlowUseCase constructor(
    private val audioTrackRepository: AudioTrackRepository,
) {
    operator fun invoke(): Flow<Boolean> {
        return audioTrackRepository.getShouldInsertAtTopOnDownloadFlow()
    }
}
