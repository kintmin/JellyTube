package com.kintmin.domain.playlist.usecase

import com.kintmin.domain.audio_track.usecase.FetchPlaylistIdOnDownloadFlowUseCase
import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.rule.resolveDownloadTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class FetchDownloadTargetPlaylistsFlowUseCase(
    private val fetchPlaylistIdOnDownloadFlowUseCase: FetchPlaylistIdOnDownloadFlowUseCase,
    private val fetchAllPlaylistFlowUseCase: FetchAllPlaylistFlowUseCase,
) {
    operator fun invoke(): Flow<DownloadTargetPlaylists> =
        combine(fetchPlaylistIdOnDownloadFlowUseCase(), fetchAllPlaylistFlowUseCase(), ::resolveDownloadTarget)
}
