package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository
import kotlinx.coroutines.flow.Flow

class FetchSleepTimerAnnouncementMediaIdFlowUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
) {
    operator fun invoke(): Flow<Int?> {
        return audioPlaySettingRepository.getSleepTimerAnnouncementMediaIdFlow()
    }
}
