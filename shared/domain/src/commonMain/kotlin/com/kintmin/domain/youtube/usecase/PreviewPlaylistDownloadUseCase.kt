package com.kintmin.domain.youtube.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.DownloadSizeEstimate
import com.kintmin.domain.audio_media.rule.SourceKey
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.youtube.model.PlaylistDownloadPreview
import com.kintmin.domain.youtube.repository.YoutubeRepository
import com.kintmin.domain.youtube.rule.YoutubeUrl
import com.kintmin.domain.youtube.rule.findYoutubeMergeTarget
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.flow.first

class PreviewPlaylistDownloadUseCase(
    private val youtubeRepository: YoutubeRepository,
    private val audioMediaRepository: AudioMediaRepository,
    private val playlistRepository: PlaylistRepository,
    private val secretModeRepository: SecretModeRepository,
    private val appLog: AppLog,
) {
    /** 영상이 섞인 주소도 재생목록 페이지 주소로 바꿔 읽는다. */
    suspend operator fun invoke(url: String): Result<PlaylistDownloadPreview> {
        val pageUrl = YoutubeUrl.playlistIdOf(url)?.let(YoutubeUrl::playlistPageUrlOf)
        return preview(pageUrl).onFailure {
            // 원문 대신 재생목록 주소만 싣는다. 공유 주소에는 비밀 곡일 수 있는 영상 id 가 섞인다.
            val extras = pageUrl?.let { mapOf("url" to it) }.orEmpty()
            appLog.sendErrorLog(ErrorLog(LogTag.DOWNLOAD, "재생목록 읽기 실패", it, extras))
        }
    }

    private suspend fun preview(pageUrl: String?): Result<PlaylistDownloadPreview> = suspendRunCatching {
        val playlist = youtubeRepository.fetchYoutubePlaylist(requireNotNull(pageUrl) { "재생목록 주소가 아닙니다" }).getOrThrow()
        val onDevice = audioMediaRepository.getAudioMediaListBySecretFlow().first()
        val generalByKey = onDevice.general.associateBy { SourceKey.of(it.source) }
        val secretByKey = onDevice.secret.associateBy { SourceKey.of(it.source) }
        val entries = playlist.entries.distinctBy { it.videoId }
        val (owned, notOwned) = entries.partition { SourceKey.of(it.url).let { key -> key in generalByKey || key in secretByKey } }
        val (toDownload, unavailable) = notOwned.partition { it.isAvailable }
        val secretOwned = owned.mapNotNull { secretByKey[SourceKey.of(it.url)] }
        PlaylistDownloadPreview(
            playlist = playlist,
            totalCount = entries.size,
            alreadyOnDeviceCount = owned.size - secretOwned.size,
            secretOnDeviceCount = secretOwned.size,
            secretOnDeviceTitles = if (secretModeRepository.isEnabledFlow.value) secretOwned.map { it.name } else null,
            downloadCount = toDownload.size,
            unavailableCount = unavailable.size,
            estimatedDownloadBytes = toDownload.sumOf { DownloadSizeEstimate.bytesFor(it.durationSeconds) },
            mergesIntoExistingPlaylist = playlistRepository.getGeneralPlaylistFlow().first()
                .findYoutubeMergeTarget(playlist.title) != null,
        )
    }
}
