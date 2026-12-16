package com.kintmin.domain.playback.usecase

import com.kintmin.domain.playback.repository.PlaybackRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog

class UpdatePlaybackSpeedUseCase constructor(
    private val audioPlaySettingRepository: PlaybackRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(speed: Float): Result<Unit> {
        return audioPlaySettingRepository.updatePlaybackSpeed(speed)
            .onSuccess { appLog.sendDebugLog(DebugLog(LogTag.PLAYBACK, "재생 속도 바꿈: speed=$speed")) }
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.PLAYBACK, "재생 속도 바꾸기 실패: speed=$speed", it)) }
    }
}
