package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.usecase.FetchPlaylistIdOnDownloadFlowUseCase
import com.kintmin.domain.audio_track.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.rule.isSecretTarget
import com.kintmin.log.AppLog
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.log.secret
import kotlinx.coroutines.flow.first

class RegisterDeviceAudioUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val fetchShouldInsertAtTopOnDownloadFlowUseCase: FetchShouldInsertAtTopOnDownloadFlowUseCase,
    private val fetchPlaylistIdOnDownloadFlowUseCase: FetchPlaylistIdOnDownloadFlowUseCase,
    private val playlistRepository: PlaylistRepository,
    private val appLog: AppLog,
) {

    /** [isPickedFile] 이면 [uri] 는 파일 선택기가 준 주소라, 제자리에서 읽을 수 없으면 복사로 들인다. */
    suspend operator fun invoke(
        uri: String,
        playlistIdOverride: Int? = null,
        isPickedFile: Boolean = false,
    ): Result<DeviceAudioRegistration> {
        // 담을 곳을 확인하기 전에 실패하면 비밀 곡일 수 있어 가린다.
        var isSecret = true
        return suspendRunCatching {
            val playlistId = playlistIdOverride ?: fetchPlaylistIdOnDownloadFlowUseCase().first()
            isSecret = playlistRepository.isSecretTarget(playlistId, appLog)
            val shouldInsertAtTop = fetchShouldInsertAtTopOnDownloadFlowUseCase().first()
            val deviceUri = if (isPickedFile) audioMediaRepository.resolveDeviceAudioUri(uri).getOrNull() else uri
            if (deviceUri != null) {
                audioMediaRepository.registerDeviceAudio(deviceUri, playlistId, shouldInsertAtTop).getOrThrow()
            } else {
                audioMediaRepository.importSharedAudio(uri, playlistId, shouldInsertAtTop).fold(
                    onSuccess = { DeviceAudioRegistration.Added(it) },
                    onFailure = { if (it is AlreadyDownloadedMedia) DeviceAudioRegistration.AlreadyExists else throw it },
                )
            }
        }
            .onSuccess { log("등록: ${secret(uri, isSecret)} -> ${it::class.simpleName}") }
            .onFailure { appLog.sendErrorLog(ErrorLog(LOG_TAG, "등록 실패: ${secret(uri, isSecret)}", it)) }
    }

    private fun log(message: String) = appLog.sendDebugLog(DebugLog(LOG_TAG, message))
}

private const val LOG_TAG = "RegisterDeviceAudio"
