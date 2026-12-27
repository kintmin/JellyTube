package com.kintmin.domain.backup.usecase

import com.kintmin.domain.audio_media.model.downloadFailureCause
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.ParallelDownloader
import com.kintmin.domain.audio_media.rule.SourceKey
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.backup.rule.withExistingDeviceAudioSources
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationProgress
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStage
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.device_transfer.rule.MigrationFiles
import com.kintmin.domain.device_transfer.rule.MigrationPlanner
import com.kintmin.domain.device_transfer.rule.applyMigratedDownloadSettings
import com.kintmin.domain.device_transfer.rule.logText
import com.kintmin.domain.device_transfer.rule.secretAudioMediaIds
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.audio_media.rule.RedownloadSource
import com.kintmin.log.AppLog
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** 곡마다 반영하지 않고 끝에 한 번에 반영한다 — 여러 재생목록의 순서를 계획 그대로 맞추려면 그래야 한다. */
class RestoreBackupUseCase(
    private val dataMigrationRepository: DataMigrationRepository,
    private val playlistRepository: PlaylistRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val audioMediaRepository: AudioMediaRepository,
    private val backupRepository: BackupRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(
        backup: BackupContent,
        onProgress: (MigrationProgress) -> Unit,
    ): Result<MigrationSummary> = suspendRunCatching {
        onProgress(MigrationProgress(MigrationStage.PLANNING))
        // 계획은 이 기기에 시스템 플레이리스트가 다 있어야 세울 수 있다.
        playlistRepository.ensureSystemPlaylists().getOrThrow()
        val target = dataMigrationRepository.fetchSnapshot().getOrThrow()
        val source = backup.snapshot.withoutUnrecoverableFiles().withExistingDeviceAudioSources(target)
            .withMelodyDeviceAudioChecked(backup.melodyDeviceAudioSha256)
        val secretIds = source.secretAudioMediaIds()
        val newAudios = MigrationPlanner.plan(source, target).newAudioMedias
        val staged = dataMigrationRepository.fetchStagedFiles(MigrationStagingArea.RESTORE).getOrThrow()

        // 기기에 같은 파일이 있으면 다시 받지 않고 잇는다. 찾지 못한 곡은 다시 받을 수 있을 때만 받는다.
        // 곡마다 파일을 끝까지 읽어 오래 걸리므로 진행을 알린다.
        val deviceAudios = newAudios.filter { it.audioFile is MigrationAudioFile.Device }
        val linked = deviceAudios.mapIndexedNotNull { index, audio ->
            linkDeviceAudio(audio, secretIds, staged, backup.lyrics)
                .also { onProgress(MigrationProgress(MigrationStage.PLANNING, doneCount = index + 1, totalCount = deviceAudios.size)) }
                ?.let { audio.id to it }
        }.toMap()
        val (redownloadable, notRestorable) = newAudios.filter { it.id !in linked }
            .partition { RedownloadSource.isRedownloadable(it.source) }
        val failures = notRestorable.map { audio ->
            if (audio.audioFile is MigrationAudioFile.Device) {
                log("기기에서 원본 파일을 찾지 못해 복원하지 않음: ${audio.logText(secretIds)}")
                MigrationFailure(audio.name, MigrationFailureReason.DEVICE_AUDIO_NOT_FOUND)
            } else {
                log("원본이 유튜브가 아니라 복원하지 않음: ${audio.logText(secretIds)}")
                MigrationFailure(audio.name, MigrationFailureReason.NOT_RESTORABLE)
            }
        }.toMutableList()

        val total = redownloadable.size
        onProgress(MigrationProgress(MigrationStage.REDOWNLOAD, doneCount = 0, totalCount = total))
        val results = ParallelDownloader.run(
            items = redownloadable,
            shouldRetry = { it.downloadFailureCause.isRetryable },
            onDone = { onProgress(MigrationProgress(MigrationStage.REDOWNLOAD, doneCount = it, totalCount = total)) },
        ) { audio -> restore(audio, secretIds, staged, backup.lyrics) }
        val restored = linked.toMutableMap()
        redownloadable.zip(results).forEach { (audio, result) ->
            result
                .onSuccess { restored[audio.id] = it }
                .onFailure {
                    logError("다시 받기 실패: ${audio.logText(secretIds)}", it)
                    failures += MigrationFailure(audio.name, MigrationFailureReason.REDOWNLOAD_FAILED, it.downloadFailureCause)
                }
        }

        onProgress(MigrationProgress(MigrationStage.APPLY))
        // 같은 곡의 다른 행이 대표로 올라와 받지 못한 곡이 들어오지 않도록 키로 뺀다.
        val excludedKeys = newAudios.filter { it.id !in restored }.map { SourceKey.of(it.source) }.toSet()
        val fullPlan = MigrationPlanner.plan(
            source.copy(
                audioMedias = source.audioMedias
                    .filter { SourceKey.of(it.source) !in excludedKeys }
                    .map { restored[it.id] ?: it },
            ),
            target,
        )
        val plan = MigrationFiles.withoutMissingEditImages(
            fullPlan,
            available = dataMigrationRepository.fetchStagedFiles(MigrationStagingArea.RESTORE).getOrThrow(),
        )
        // 반영과 그 뒤 정리는 한 덩어리로 끝낸다. 커밋 뒤에 끊기면 DB 는 바뀌었는데 설정과 임시 공간이 그대로 남는다.
        withContext(NonCancellable) {
            val applied = dataMigrationRepository.applyPlan(MigrationStagingArea.RESTORE, plan).getOrThrow()
            // 반영이 끝났다. 여기부터는 실패해도 기록만 한다.
            dataMigrationRepository.clearStaging(MigrationStagingArea.RESTORE).onFailure { logError("임시 공간 정리 실패", it) }
            backup.downloadSettings?.let { settings ->
                suspendRunCatching { audioTrackRepository.applyMigratedDownloadSettings(settings, plan, applied, target) }
                    .onFailure { logError("다운로드 설정 반영 실패", it) }
            }
            adoptInstallIdIfFirstBackup(backup.installId)
        }
        MigrationSummary(
            newAudioMediaCount = plan.newAudioMedias.size,
            newPlaylistCount = plan.newPlaylists.size,
            newMelodyProjectCount = plan.melodyProjects.size,
            redownloadedCount = restored.size - linked.size,
            failures = failures,
        ).also { log("복원 완료: ${it.logText()}") }
    }.onFailure {
        logError("복원 중단", it)
    }

    /** 이미 백업하던 기기까지 물려받으면 공유 폴더를 쓰는 두 기기가 한 파일을 두고 번갈아 덮는다. */
    private suspend fun adoptInstallIdIfFirstBackup(installId: String?) {
        if (installId == null) return
        suspendRunCatching {
            if (backupRepository.getStatusFlow().first().lastSuccessMillis != null) return@suspendRunCatching
            backupRepository.adoptInstallId(installId).getOrThrow()
        }.onFailure { logError("설치 값 이어받기 실패", it) }
    }

    /** 이어지지 않으면 null. */
    private suspend fun linkDeviceAudio(
        audio: MigrationAudioMedia,
        secretIds: Set<Int>,
        staged: Set<MigrationFile>,
        lyrics: Map<String, String>,
    ): MigrationAudioMedia? {
        val deviceAudio = audio.audioFile as? MigrationAudioFile.Device ?: return null
        val match = dataMigrationRepository.matchDeviceAudio(MigrationStagingArea.RESTORE, deviceAudio)
            .getOrElse { error ->
                logError("기기 원본 확인 실패: ${audio.logText(secretIds)}", error)
                return null
            } ?: return null
        return audio.copy(
            imageFileName = match.imageFileName ?: audio.imageFileName?.let { stageThumbnail(audio, secretIds, it, staged) },
            lyricFileName = audio.lyricFileName?.let { stageLyric(it, lyrics, staged) },
        )
    }

    private suspend fun restore(
        audio: MigrationAudioMedia,
        secretIds: Set<Int>,
        staged: Set<MigrationFile>,
        lyrics: Map<String, String>,
    ): MigrationAudioMedia {
        val base = audio.appAudioFile?.name?.let(::baseNameOf) ?: "restore-${audio.id}"
        val stagedAudio = staged.firstOrNull { it.kind == MigrationFileKind.AUDIO && it.baseName == base }
        var duration = audio.rawAudioDurationSeconds
        val audioFileName = stagedAudio?.name ?: run {
            val downloaded = audioMediaRepository.downloadAudioFile(audio.source).getOrThrow()
            val ext = downloaded.fileNameWithExt.substringAfterLast('.', missingDelimiterValue = "")
            val name = if (ext.isEmpty()) base else "$base.$ext"
            try {
                dataMigrationRepository.stageLocalFile(MigrationStagingArea.RESTORE, downloaded.fileFullPath, MigrationFile(MigrationFileKind.AUDIO, name))
                    .getOrThrow()
            } catch (e: Throwable) {
                // 옮기기 전에 끊기면 받은 파일을 가리키는 행이 없어 두면 고아가 된다.
                withContext(NonCancellable) { audioMediaRepository.deleteFileAtFullPath(downloaded.fileFullPath) }
                throw e
            }
            duration = downloaded.durationSeconds ?: duration
            name
        }
        return audio.copy(
            audioFile = MigrationAudioFile.App(audioFileName),
            rawAudioDurationSeconds = duration,
            imageFileName = audio.imageFileName?.let { stageThumbnail(audio, secretIds, it, staged) },
            lyricFileName = audio.lyricFileName?.let { stageLyric(it, lyrics, staged) },
        )
    }

    private suspend fun stageThumbnail(audio: MigrationAudioMedia, secretIds: Set<Int>, imageFileName: String, staged: Set<MigrationFile>): String? {
        val base = baseNameOf(imageFileName) ?: return null
        staged.firstOrNull { it.kind == MigrationFileKind.IMAGE && it.baseName == base }?.let { return it.name }
        val videoId = RedownloadSource.videoIdOf(audio.source) ?: return null
        val savedName = audioMediaRepository.saveThumbnail(thumbnailUrlOf(videoId), base)
            .getOrElse { error -> return skip(error, "썸네일 받기 실패: ${audio.logText(secretIds)}") }
        val file = MigrationFile(MigrationFileKind.IMAGE, savedName)
        val path = dataMigrationRepository.resolveFilePath(file).getOrElse { error -> return skip(error, "썸네일 경로 실패: $savedName") }
        dataMigrationRepository.stageLocalFile(MigrationStagingArea.RESTORE, path, file).getOrElse { error ->
            withContext(NonCancellable) { audioMediaRepository.deleteFileAtFullPath(path) }
            return skip(error, "썸네일 옮기기 실패: $savedName")
        }
        return savedName
    }

    private suspend fun stageLyric(lyricFileName: String, lyrics: Map<String, String>, staged: Set<MigrationFile>): String? {
        if (!MigrationFiles.isSafeName(lyricFileName)) return null
        val file = MigrationFile(MigrationFileKind.LYRIC, lyricFileName)
        if (file in staged) return lyricFileName
        val text = lyrics[lyricFileName] ?: return null
        dataMigrationRepository.stageText(MigrationStagingArea.RESTORE, file, text).getOrElse { error -> return skip(error, "가사 쓰기 실패: $lyricFileName") }
        return lyricFileName
    }

    private fun skip(error: Throwable, message: String): String? {
        logError(message, error)
        return null
    }

    /** 백업에 적힌 이름은 이 기기에서 만들 파일 이름이 된다. 디렉터리를 벗어나는 이름은 쓰지 않는다. */
    private fun baseNameOf(fileName: String): String? =
        fileName.takeIf(MigrationFiles::isSafeName)?.substringBeforeLast('.')?.ifEmpty { null }

    private val MigrationFile.baseName get() = name.substringBeforeLast('.')

    private fun thumbnailUrlOf(videoId: String) = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    /** 편집본과 커스텀 이미지, 프로젝트가 복사해 가진 음원은 백업에 없고 원본에서 다시 받을 수도 없다. */
    private fun MigrationSnapshot.withoutUnrecoverableFiles() = copy(
        audioMedias = audioMedias.map { it.copy(editedAudioFileName = null, editedAudioDurationSeconds = null) },
        playlists = playlists.map { it.copy(customImageFileName = null) },
        melodyProjects = melodyProjects.map { project ->
            project.copy(score = project.score.mapMaterials { if (it is MelodyMaterial.CopiedAudio) it.disconnected() else it })
        },
    )

    /** 주소만 믿고 이으면 다른 파일을 조용히 튼다. 내용이 같지 않으면 끊긴 레이어로 둔다. */
    private suspend fun MigrationSnapshot.withMelodyDeviceAudioChecked(sha256ByUri: Map<String, String>): MigrationSnapshot {
        val sameUris = sha256ByUri.filter { (uri, sha256) -> dataMigrationRepository.computeDeviceAudioSha256(uri).getOrNull() == sha256 }.keys
        return copy(
            melodyProjects = melodyProjects.map { project ->
                project.copy(
                    score = project.score.mapMaterials {
                        if (it is MelodyMaterial.DeviceAudio && it.uri !in sameUris) it.disconnected() else it
                    },
                )
            },
        )
    }

    private fun log(message: String) {
        appLog.sendDebugLog(DebugLog("RestoreBackupUseCase", message))
    }

    private fun logError(message: String, error: Throwable) {
        appLog.sendErrorLog(ErrorLog("RestoreBackupUseCase", message, error))
    }
}
