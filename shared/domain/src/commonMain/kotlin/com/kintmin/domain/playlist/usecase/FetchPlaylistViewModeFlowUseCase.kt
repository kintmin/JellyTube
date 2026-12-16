package com.kintmin.domain.playlist.usecase

import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.domain.playlist.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow

class FetchPlaylistViewModeFlowUseCase constructor(
    private val playlistRepository: PlaylistRepository,
) {
    operator fun invoke(): Flow<PlaylistViewMode> {
        return playlistRepository.getPlaylistViewModeFlow()
    }
}
