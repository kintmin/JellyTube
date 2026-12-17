package com.kintmin.presentation.ui.listening_mode.entry

import com.kintmin.domain.audio_track.usecase.FetchAudioMediaListFlowUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.toMediaControlData
import kotlinx.coroutines.flow.first

enum class ListeningModeEntryResult { ENTER, ASK, FAILED }

/** 감상모드는 듣고 있는 플레이리스트의 표지를 띄우므로, 플레이리스트에서 들어오면 그것을 틀어 맞춘다. */
class ListeningModeEntry(
    private val playbackController: PlaybackController,
    private val fetchAudioMediaListFlowUseCase: FetchAudioMediaListFlowUseCase,
    private val appLog: AppLog,
) {
    /** 다른 플레이리스트가 큐에 있으면 멈춰 있어도 듣던 자리를 덮게 되므로 [confirmed] 전에는 묻는다. */
    suspend fun enter(playlistId: Int, confirmed: Boolean): ListeningModeEntryResult {
        val currentPlaylistId = playbackController.currentPlaylistId
        if (currentPlaylistId == playlistId) return ListeningModeEntryResult.ENTER
        if (currentPlaylistId != null && !confirmed) return ListeningModeEntryResult.ASK

        val mediaControlDataList = fetchAudioMediaListFlowUseCase(playlistId).first()
            .map { it.audioMedia.toMediaControlData() }
        return playbackController.playFromPlaylist(playlistId, null, mediaControlDataList).fold(
            onSuccess = { ListeningModeEntryResult.ENTER },
            onFailure = {
                appLog.sendErrorLog(ErrorLog("ListeningModeEntry", "재생 시작 실패: playlistId=$playlistId", it))
                ListeningModeEntryResult.FAILED
            },
        )
    }

    companion object {
        const val PLAY_FAILED_MESSAGE = "재생을 시작하지 못해 감상모드로 들어가지 못했습니다. 잠시 뒤 다시 시도해 주세요."
    }
}
