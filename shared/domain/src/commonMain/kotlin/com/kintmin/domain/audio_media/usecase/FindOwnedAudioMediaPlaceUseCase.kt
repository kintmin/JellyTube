package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlace
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.findSameSong
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import kotlinx.coroutines.flow.first

class FindOwnedAudioMediaPlaceUseCase(
    private val audioMediaRepository: AudioMediaRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val secretModeRepository: SecretModeRepository,
) {
    /** 받은 적 없는 곡이면 null. 비밀 곡인지 확인하지 못하면 실패다 — 짐작으로 답하면 없는 비밀을 알리게 된다. */
    suspend operator fun invoke(downloadUrl: String, playlistIdOnDownload: Int?): Result<OwnedAudioMediaPlace?> = suspendRunCatching {
        val owned = audioMediaRepository.findSameSong(downloadUrl) ?: return@suspendRunCatching null
        val isSecret = owned.id in audioTrackRepository.getSecretAudioMediaIdListFlow().first()
        if (isSecret && !secretModeRepository.isEnabledFlow.value) return@suspendRunCatching OwnedAudioMediaPlace.Secret
        val linked = audioTrackRepository.getPlaylistIdListFlow(owned.id).first().toSet()
        val playlists = if (isSecret) playlistRepository.getSecretPlaylistFlow() else playlistRepository.getGeneralPlaylistFlow()
        val places = playlists.first()
            .filter { it.id in linked && !it.type.containsEveryTrack }
            .sortedByDescending { it.id == playlistIdOnDownload }
        OwnedAudioMediaPlace.Playlists(places.map { it.name })
    }
}
