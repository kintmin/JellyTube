package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.thumbnail_edit.repository.ThumbnailEditRepository
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.flow.first

class CleanupAnomalousDataUseCase constructor(
    private val audioMediaRepository: AudioMediaRepository,
    private val playlistRepository: PlaylistRepository,
    private val audioEditRepository: AudioEditRepository,
    private val thumbnailEditRepository: ThumbnailEditRepository,
    private val melodyProjectRepository: MelodyProjectRepository,
    private val appLog: AppLog,
) {

    suspend operator fun invoke(): Result<Int> = suspendRunCatching {
        appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "track 연결 없는 음원 정리 시작"))

        val orphanMediaList = audioMediaRepository.deleteOrphanAudioMedia().getOrThrow()
        orphanMediaList.forEach {
            appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "음원 row 삭제 완료: id=${it.id}"))
        }

        // 커밋 후 orphan row가 참조하던 파일 삭제
        orphanMediaList.forEach { media ->
            // 기기의 원본은 사용자가 다른 앱에서도 쓰는 파일이라 지우지 않는다.
            (media.audioFile as? AudioFile.App)?.let { deleteFileSafely(it.fullPath) }
            media.editedAudioFileFullPath?.let { deleteFileSafely(it) }
            media.imageFileFullPath?.let { deleteFileSafely(it) }
            media.customImageFileFullPath?.let { deleteFileSafely(it) }
        }

        appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "track 연결 없는 음원 정리 완료"))

        // 렌더 중이거나 DB 연결 직전인 편집본·썸네일·멜로디는 아직 참조가 없어 고아로 보인다.
        if (audioEditRepository.observeSavingAudioMediaIds().first().isNotEmpty() ||
            melodyProjectRepository.observeSavingProjectIds().first().isNotEmpty()
        ) {
            appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "편집본이나 멜로디 저장 중이라 DB 연결 없는 파일 정리 건너뜀"))
            return@suspendRunCatching orphanMediaList.size
        }

        appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "DB 연결 없는 파일 정리 시작"))

        // 2) DB 어디에도 매칭되지 않는 고아 파일 삭제
        // 화이트리스트 = 남아있는 모든 음원의 오디오(원본+편집본)/이미지 전체경로 ∪ 플레이리스트 커스텀 이미지 ∪ 썸네일 편집 문서가 가리키는 그림
        val referencedFileFullPaths = buildSet {
            audioMediaRepository.getAudioMediaListIncludingSecret().getOrThrow().forEach { media ->
                (media.audioFile as? AudioFile.App)?.let { add(it.fullPath) }
                // 편집본도 오디오 디렉토리에 있어 파일 목록에 잡힌다. 빠뜨리면 정리 때 삭제된다.
                media.editedAudioFileFullPath?.let { add(it) }
                // 정본은 썸네일을 바꿔도 되돌릴 수 있게 남겨 두는 것이라 참조가 없어 보여도 지우지 않는다.
                media.imageFileFullPath?.let { add(it) }
                media.customImageFileFullPath?.let { add(it) }
            }
            // 플레이리스트는 일반과 비밀 사이를 오가지 않아 따로 읽어도 빠지는 것이 없다.
            (playlistRepository.getGeneralPlaylistFlow().first() + playlistRepository.getSecretPlaylistFlow().first()).forEach { playlist ->
                playlist.imageFileFullPath?.let { add(it) }
            }
            // 읽지 못하면 참조를 알 수 없으므로 정리를 멈춘다. 모르는 채로 지우면 문서의 레이어가 사라진다.
            addAll(thumbnailEditRepository.listReferencedImageFileFullPaths().getOrThrow())
        }
        val orphanFileFullPaths = audioMediaRepository.listAudioAndImageFileFullPaths().getOrThrow()
            .filterNot { it in referencedFileFullPaths }
        orphanFileFullPaths.forEach { deleteFileSafely(it) }

        appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "DB 연결 없는 파일 정리 완료"))

        // 읽지 못하는 프로젝트가 있으면 멈춘다. 앞에서 끝난 정리까지 실패로 알리지 않는다.
        val unusedMaterialCount = melodyProjectRepository.deleteUnusedMaterials()
            .onFailure { appLog.sendErrorLog(ErrorLog(LogTag.AUDIO_MEDIA, "쓰지 않는 멜로디 음원 정리 실패", it)) }
            .getOrDefault(0)
        appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "쓰지 않는 멜로디 음원 정리 완료: $unusedMaterialCount"))

        val anomalyCount = orphanMediaList.size + orphanFileFullPaths.size + unusedMaterialCount
        anomalyCount
    }.onFailure {
        appLog.sendErrorLog(ErrorLog(LogTag.AUDIO_MEDIA, "이상 데이터 정리 실패", it))
    }

    private suspend fun deleteFileSafely(fileFullPath: String) {
        audioMediaRepository.deleteFileAtFullPath(fileFullPath).onSuccess {
            appLog.sendDebugLog(DebugLog(LogTag.AUDIO_MEDIA, "파일 삭제 완료: $fileFullPath"))
        }.onFailure {
            appLog.sendErrorLog(ErrorLog(LogTag.AUDIO_MEDIA, "파일 삭제 실패: $fileFullPath", it))
        }
    }
}
