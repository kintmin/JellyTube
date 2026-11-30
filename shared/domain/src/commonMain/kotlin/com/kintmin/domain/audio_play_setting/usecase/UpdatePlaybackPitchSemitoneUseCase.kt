package com.kintmin.domain.audio_play_setting.usecase

import com.kintmin.domain.audio_play_setting.repository.AudioPlaySettingRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog

class UpdatePlaybackPitchSemitoneUseCase constructor(
    private val audioPlaySettingRepository: AudioPlaySettingRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(semitone: Int): Result<Unit> {
        return audioPlaySettingRepository.updatePlaybackPitchSemitone(semitone)
            .onSuccess { appLog.sendDebugLog(DebugLog(LogTag.PLAYBACK, "음정 바꿈: semitone=$semitone")) }
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.PLAYBACK, "음정 바꾸기 실패: semitone=$semitone", it)) }
    }
}
