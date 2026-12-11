package com.kintmin.domain.audio_track.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.playlist.model.Playlist

class GetFirstLandedPlaylistUseCase(
    private val audioTrackRepository: AudioTrackRepository,
) {
    suspend operator fun invoke(audioMediaId: Int): Result<Playlist?> =
        audioTrackRepository.getFirstLandedPlaylist(audioMediaId)
}
