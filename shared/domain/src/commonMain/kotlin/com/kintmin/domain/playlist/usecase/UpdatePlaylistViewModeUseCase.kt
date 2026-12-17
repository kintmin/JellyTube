package com.kintmin.domain.playlist.usecase

import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.domain.playlist.repository.PlaylistRepository

class UpdatePlaylistViewModeUseCase constructor(
    private val playlistRepository: PlaylistRepository,
) {
    suspend operator fun invoke(value: PlaylistViewMode): Result<Unit> {
        return playlistRepository.updatePlaylistViewMode(value)
    }
}
