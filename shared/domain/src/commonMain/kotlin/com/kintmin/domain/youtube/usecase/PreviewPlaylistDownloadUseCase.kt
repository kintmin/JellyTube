package com.kintmin.domain.youtube.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.DownloadSizeEstimate
import com.kintmin.domain.audio_media.rule.SourceKey
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.secret_mode.rule.secretAudioMediaJudge
import com.kintmin.domain.youtube.model.PlaylistDownloadPreview
import com.kintmin.domain.youtube.repository.YoutubeRepository
import com.kintmin.domain.youtube.rule.YoutubeUrl
import com.kintmin.domain.youtube.rule.findYoutubeMergeTarget
import com.kintmin.log.AppLog
import kotlinx.coroutines.flow.first

class PreviewPlaylistDownloadUseCase(
    private val youtubeRepository: YoutubeRepository,
    private val audioMediaRepository: AudioMediaRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val secretModeRepository: SecretModeRepository,
    private val appLog: AppLog,
) {
    /** 영상이 섞인 주소도 재생목록 페이지 주소로 바꿔 읽는다. */
    suspend operator fun invoke(url: String): Result<PlaylistDownloadPreview> = suspendRunCatching {
        val playlistId = requireNotNull(YoutubeUrl.playlistIdOf(url)) { "재생목록 주소가 아닙니다: $url" }
        val playlist = youtubeRepository.fetchYoutubePlaylist(YoutubeUrl.playlistPageUrlOf(playlistId)).getOrThrow()
        val ownedByKey = audioMediaRepository.getAudioMediaListFlow().first().associateBy { SourceKey.of(it.source) }
        val entries = playlist.entries.distinctBy { it.videoId }
        val (owned, notOwned) = entries.partition { SourceKey.of(it.url) in ownedByKey }
        val (toDownload, unavailable) = notOwned.partition { it.isAvailable }
        val isSecret = audioTrackRepository.secretAudioMediaJudge(appLog)
        val secretOwned = owned.mapNotNull { ownedByKey[SourceKey.of(it.url)] }.filter { isSecret(it.id) }
        PlaylistDownloadPreview(
            playlist = playlist,
            totalCount = entries.size,
            alreadyOnDeviceCount = owned.size - secretOwned.size,
            secretOnDeviceCount = secretOwned.size,
            secretOnDeviceTitles = if (secretModeRepository.isEnabledFlow.value) secretOwned.map { it.name } else null,
            downloadCount = toDownload.size,
            unavailableCount = unavailable.size,
            estimatedDownloadBytes = toDownload.sumOf { DownloadSizeEstimate.bytesFor(it.durationSeconds) },
            mergesIntoExistingPlaylist = playlistRepository.getAllPlaylistFlow().first()
                .findYoutubeMergeTarget(playlist.title) != null,
        )
    }
}
