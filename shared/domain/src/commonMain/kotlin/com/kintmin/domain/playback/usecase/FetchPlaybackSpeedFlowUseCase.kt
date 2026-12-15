package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository
import kotlinx.coroutines.flow.Flow

class FetchPlaybackSpeedFlowUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
) {
    operator fun invoke(): Flow<Float> {
        return audioPlaySettingRepository.getPlaybackSpeedFlow()
    }
}
