package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository

class UpdateSleepTimerMinutesUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
) {
    suspend operator fun invoke(minutes: Int): Result<Unit> {
        return audioPlaySettingRepository.updateSleepTimerMinutes(minutes)
    }
}
