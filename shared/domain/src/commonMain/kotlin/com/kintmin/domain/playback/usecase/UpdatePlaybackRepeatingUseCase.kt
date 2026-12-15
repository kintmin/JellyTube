package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository

class UpdatePlaybackRepeatingUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
) {
    suspend operator fun invoke(isRepeating: Boolean): Result<Unit> {
        return audioPlaySettingRepository.updateIsPlaybackRepeating(isRepeating)
    }
}