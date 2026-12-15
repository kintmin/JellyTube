package com.kintmin.domain.audio_track.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog

class UpdateShouldInsertAtTopOnDownloadUseCase constructor(
    private val audioTrackRepository: AudioTrackRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(value: Boolean): Result<Unit> {
        return audioTrackRepository.updateShouldInsertAtTopOnDownload(value)
            .onSuccess { appLog.sendDebugLog(DebugLog(LogTag.DOWNLOAD, "다운로드 시 맨 위에 추가: $value")) }
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.DOWNLOAD, "맨 위에 추가 설정 실패: $value", it)) }
    }
}
