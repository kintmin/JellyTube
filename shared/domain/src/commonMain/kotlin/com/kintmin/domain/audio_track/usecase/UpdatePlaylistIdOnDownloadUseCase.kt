package com.kintmin.domain.audio_track.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog

class UpdatePlaylistIdOnDownloadUseCase constructor(
    private val audioTrackRepository: AudioTrackRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(playlistId: Int): Result<Unit> {
        return audioTrackRepository.updatePlaylistIdOnDownload(playlistId)
            .onSuccess { appLog.sendDebugLog(DebugLog(LogTag.DOWNLOAD, "다운로드 대상 플레이리스트: $playlistId")) }
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.DOWNLOAD, "다운로드 대상 바꾸기 실패: $playlistId", it)) }
    }
}
