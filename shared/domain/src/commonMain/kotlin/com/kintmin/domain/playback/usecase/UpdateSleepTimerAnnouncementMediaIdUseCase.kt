package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository

class UpdateSleepTimerAnnouncementMediaIdUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
) {
    suspend operator fun invoke(mediaId: Int?): Result<Unit> {
        return audioPlaySettingRepository.updateSleepTimerAnnouncementMediaId(mediaId)
    }
}
