package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlace
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.secret_mode.secretAudioMediaJudge
import com.kintmin.log.AppLog
import kotlinx.coroutines.flow.first

class FindOwnedAudioMediaPlaceUseCase(
    private val audioMediaRepository: AudioMediaRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val secretModeRepository: SecretModeRepository,
    private val appLog: AppLog,
) {
    /** 받은 적 없는 주소면 null. 받기와 같은 기준으로 가려야 "이미 있다" 고 한 곡이 실제로 막힌다. */
    suspend operator fun invoke(downloadUrl: String, playlistIdOnDownload: Int?): Result<OwnedAudioMediaPlace?> = suspendRunCatching {
        val owned = audioMediaRepository.getAudioMediaBySource(downloadUrl).getOrNull() ?: return@suspendRunCatching null
        val isSecret = audioTrackRepository.secretAudioMediaJudge(appLog)(owned.id)
        if (isSecret && !secretModeRepository.isEnabledFlow.value) return@suspendRunCatching OwnedAudioMediaPlace.Secret
        val linked = audioTrackRepository.getPlaylistIdListFlow(owned.id).first().toSet()
        val places = playlistRepository.getAllPlaylistFlow().first()
            .filter { it.id in linked && it.type != PlaylistType.TOTAL && it.type != PlaylistType.SECRET_TOTAL }
            .sortedByDescending { it.id == playlistIdOnDownload }
        OwnedAudioMediaPlace.Playlists(places.map { it.name })
    }
}
