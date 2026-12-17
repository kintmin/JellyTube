package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository
import kotlinx.coroutines.flow.Flow

class FetchSleepTimerMinutesFlowUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
) {
    operator fun invoke(): Flow<Int> {
        return audioPlaySettingRepository.getSleepTimerMinutesFlow()
    }
}
