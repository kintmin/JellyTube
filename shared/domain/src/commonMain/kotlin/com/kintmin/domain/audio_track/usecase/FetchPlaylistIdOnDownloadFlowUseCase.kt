package com.kintmin.domain.audio_track.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import kotlinx.coroutines.flow.Flow

class FetchPlaylistIdOnDownloadFlowUseCase constructor(
    private val audioTrackRepository: AudioTrackRepository,
) {
    operator fun invoke(): Flow<Int?> {
        return audioTrackRepository.getPlaylistIdOnDownloadFlow()
    }
}
