package com.kintmin.domain.audio_play_setting.usecase

import com.kintmin.domain.audio_play_setting.repository.AudioPlaySettingRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog

class UpdatePlaybackSpeedUseCase constructor(
    private val audioPlaySettingRepository: AudioPlaySettingRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(speed: Float): Result<Unit> {
        return audioPlaySettingRepository.updatePlaybackSpeed(speed)
            .onSuccess { appLog.sendDebugLog(DebugLog(LogTag.PLAYBACK, "재생 속도 바꿈: speed=$speed")) }
    }
}
