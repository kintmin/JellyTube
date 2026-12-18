package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlacement
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.findSameSong
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.log.secret
import kotlinx.coroutines.flow.first

/** 이미 있는 곡은 받지 않고 받을 곳에 담는다. */
class PlaceOwnedAudioMediaOnDownloadUseCase(
    private val audioMediaRepository: AudioMediaRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val playlistRepository: PlaylistRepository,
    private val secretModeRepository: SecretModeRepository,
    private val appLog: AppLog,
) {
    /** 받은 적 없는 곡이면 null 이다. 비밀 곡은 [releaseFromSecret] 일 때만 드러난 곳에 담는다. */
    suspend operator fun invoke(
        downloadUrl: String,
        playlistIdOnDownload: Int?,
        releaseFromSecret: Boolean = false,
    ): Result<OwnedAudioMediaPlacement?> = suspendRunCatching {
        val owned = audioMediaRepository.findSameSong(downloadUrl) ?: return@suspendRunCatching null
        // 비밀 곡인지 확인하지 못하면 실패다 — 짐작하면 없는 비밀을 알리거나 비밀 곡을 드러난 곳에 담는다.
        val isSecret = owned.id in audioTrackRepository.getSecretAudioMediaIdListFlow().first()
        val isSecretModeEnabled = secretModeRepository.isEnabledFlow.value
        if (isSecret && !isSecretModeEnabled) {
            log("이미 비밀 플레이리스트에 있는 곡이라 받지 않음: ${secret(downloadUrl, isSecret = true)}")
            return@suspendRunCatching OwnedAudioMediaPlacement.SecretLocked
        }

        val playlists = playlistRepository.getGeneralPlaylistFlow().first() +
            if (isSecretModeEnabled) playlistRepository.getSecretPlaylistFlow().first() else emptyList()
        // 고를 수 없는 곳이 받을 곳이면 새로 받을 때처럼 '미분류' 로 떨어진다.
        val target = playlists.firstOrNull { it.id == playlistIdOnDownload && it.type.canBeDownloadTarget }
            ?: playlists.first { it.type == PlaylistType.UNCATEGORIZED }
        val linked = audioTrackRepository.getPlaylistIdListFlow(owned.id).first().toSet()
        val targetLog = "audioMediaId=${owned.id} → ${secret(target.name, target.type.isSecret)}"

        when {
            target.id in linked -> OwnedAudioMediaPlacement.AlreadyInTarget(target.name)

            isSecret && !target.type.isSecret -> {
                if (!releaseFromSecret) {
                    return@suspendRunCatching OwnedAudioMediaPlacement.NeedsSecretRelease(
                        audioMediaName = owned.name,
                        secretPlaylistNames = playlists.filter { it.id in linked && it.type == PlaylistType.SECRET }.map { it.name },
                        targetPlaylistName = target.name,
                    )
                }
                audioTrackRepository.releaseFromSecretAndAddTrack(target.id, listOf(owned.id), shouldInsertAtTop()).getOrThrow()
                log("이미 있는 비밀 곡을 비밀에서 빼 받을 곳에 담음: $targetLog")
                OwnedAudioMediaPlacement.Added(target.name, isReleasedFromSecret = true, isUnlinkedFromOpenPlaylists = false)
            }

            target.type == PlaylistType.UNCATEGORIZED -> OwnedAudioMediaPlacement.AlreadyClassified(
                playlists.filter { it.id in linked && it.type == PlaylistType.USER }.map { it.name },
            )

            else -> {
                val added = audioTrackRepository.addCustomAudioTrack(target.id, listOf(owned.id), shouldInsertAtTop()).getOrThrow()
                log("이미 있는 곡을 받을 곳에 담음: $targetLog")
                OwnedAudioMediaPlacement.Added(
                    playlistName = target.name,
                    isReleasedFromSecret = false,
                    isUnlinkedFromOpenPlaylists = added.unlinkedAudioMediaCount > 0,
                )
            }
        }
    }.onFailure {
        appLog.sendErrorLog(ErrorLog(LogTag.DOWNLOAD, "이미 있는 곡을 받을 곳에 담지 못함", it))
    }

    private suspend fun shouldInsertAtTop(): Boolean = audioTrackRepository.getShouldInsertAtTopOnDownloadFlow().first()

    private fun log(message: String) {
        appLog.sendDebugLog(DebugLog(LogTag.DOWNLOAD, message))
    }
}
