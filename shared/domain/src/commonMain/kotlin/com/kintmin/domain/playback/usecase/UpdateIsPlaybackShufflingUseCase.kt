package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository

class UpdateIsPlaybackShufflingUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
) {
    suspend operator fun invoke(isShuffling: Boolean): Result<Unit> {
        return audioPlaySettingRepository.updateIsPlaybackShuffling(isShuffling)
    }
}