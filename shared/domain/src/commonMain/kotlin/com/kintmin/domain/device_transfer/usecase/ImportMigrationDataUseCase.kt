package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.audio_media.model.DownloadedAudioFile
import com.kintmin.domain.audio_media.model.downloadFailureCause
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.SourceKey
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.model.MigrationChoice
import com.kintmin.domain.device_transfer.model.MigrationDeclinedException
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileEntry
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.model.MigrationFileUnavailableException
import com.kintmin.domain.device_transfer.model.MigrationPlan
import com.kintmin.domain.device_transfer.model.MigrationPreview
import com.kintmin.domain.device_transfer.model.MigrationProgress
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.model.MigrationSnapshot
import com.kintmin.domain.device_transfer.model.MigrationStage
import com.kintmin.domain.device_transfer.model.MigrationStagingArea
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.device_transfer.rule.MigrationFiles
import com.kintmin.domain.device_transfer.rule.MigrationMelodyProjects
import com.kintmin.domain.device_transfer.rule.MigrationPlanner
import com.kintmin.domain.device_transfer.rule.MigrationScopes
import com.kintmin.domain.device_transfer.rule.applyMigratedDownloadSettings
import com.kintmin.domain.device_transfer.rule.logText
import com.kintmin.domain.device_transfer.rule.migrationFile
import com.kintmin.domain.device_transfer.rule.secretAudioMediaIds
import com.kintmin.domain.device.repository.DeviceStatusRepository
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.audio_media.rule.RedownloadSource
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * 보내는 기기의 데이터를 받아 이 기기에 합친다. 곡 하나의 실패는 그 곡을 빼고 계속하고
 * ([MigrationSummary.failures]), 그 밖의 실패는 전체를 멈춘다. 다시 부르면 받아 둔 파일은 건너뛰고
 * 빠진 곡만 이어 받는다.
 */
class ImportMigrationDataUseCase constructor(
    private val dataMigrationRepository: DataMigrationRepository,
    private val playlistRepository: PlaylistRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val audioMediaRepository: AudioMediaRepository,
    private val deviceStatusRepository: DeviceStatusRepository,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(
        endpoint: MigrationEndpoint,
        token: String,
        onProgress: (MigrationProgress) -> Unit,
        confirm: suspend (MigrationPreview) -> MigrationChoice?,
    ): Result<MigrationSummary> = suspendRunCatching {
        onProgress(MigrationProgress(MigrationStage.PLANNING))
        // 계획은 받는 쪽 시스템 플레이리스트가 다 있어야 세울 수 있다.
        playlistRepository.ensureSystemPlaylists().getOrThrow()
        val export = dataMigrationRepository.fetchRemoteExport(endpoint, token).getOrThrow()
        val availableEntries = export.files.filter { MigrationFiles.isSafeName(it.file.name) }
        val target = dataMigrationRepository.fetchSnapshot().getOrThrow()
        val sent = MigrationMelodyProjects.withoutUnusedAudioMedias(export.snapshot, target)
        val available = MigrationFiles.keepAvailable(sent, availableEntries.map { it.file }.toSet())
        val secretIds = export.snapshot.secretAudioMediaIds()

        val sizeByFile = availableEntries.associate { it.file to it.size }
        // 확인 화면은 아무것도 합치지 않은 상태로 열린다. 기본값은 전부 합치는 쪽이라 새로 생길
        // 플레이리스트의 커버 이미지를 빠뜨린다.
        val previewChoice = MigrationChoice(mergingPlaylistSourceIds = emptySet())
        fun receiveBytes(snapshot: MigrationSnapshot) =
            MigrationPlanner.plan(snapshot, target, previewChoice).requiredFiles.sumOf { sizeByFile[it] ?: 0L }
        val preview = MigrationPlanner.preview(available, target).copy(
            receiveBytesWithSecret = receiveBytes(available),
            receiveBytesWithoutSecret = receiveBytes(MigrationScopes.narrow(available, MigrationScope.Everything(includesSecret = false))),
            availableStorageBytes = deviceStatusRepository.getSystemMemory().getOrNull()?.availableStorage,
        )
        // 목록은 이미 손에 있고 파일은 아직 받지 않았다. 묻기에 돈이 들지 않는 유일한 자리다.
        val choice = confirm(preview) ?: run {
            dataMigrationRepository.notifyDeclined(endpoint, token).onFailure { logError("받지 않기 알림 실패", it) }
            throw MigrationDeclinedException()
        }
        // 비밀을 받지 않기로 하면 여기서 뺀다 — 아래 계획과 전송 파일 목록이 모두 스냅샷에서 유도된다.
        val accepted = if (choice.includesSecret) {
            available
        } else {
            MigrationScopes.narrow(available, MigrationScope.Everything(includesSecret = false))
        }

        // 보내는 기기에 음원 파일이 없는 곡은 계획 전에 빠진다. 같은 곡의 다른 행으로 들어오거나 이미 이 기기에
        // 있으면 실패가 아니다.
        val targetKeys = target.audioMedias.map { SourceKey.of(it.source) }.toSet()
        val availableKeys = available.audioMedias.map { SourceKey.of(it.source) }.toSet()
        val missingOnSender = sent.audioMedias
            .filter { SourceKey.of(it.source) !in availableKeys }
            .filter { SourceKey.of(it.source) !in targetKeys }
            .distinctBy { SourceKey.of(it.source) }
        missingOnSender.forEach { log("보내는 기기에 음원 파일이 없음: ${it.logText(secretIds)}") }

        val unplayable = MigrationPlanner.plan(accepted, target, choice).newAudioMedias
            .filter { it.appAudioFile?.name?.let(dataMigrationRepository::isPlayableAudioFile) == false }
        val (redownloadable, unsupported) = unplayable.partition { RedownloadSource.isRedownloadable(it.source) }
        unsupported.forEach {
            val size = it.appAudioFile?.let(sizeByFile::get)
            log("재생할 수 없는 형식이라 들여오지 않음: ${it.logText(secretIds, size)}")
        }
        val failures = (
            missingOnSender.map { MigrationFailure(it.name, MigrationFailureReason.MISSING_ON_SENDER) } +
                unsupported.map { MigrationFailure(it.name, MigrationFailureReason.UNSUPPORTED_FORMAT) }
            ).toMutableList()
        val redownloaded = redownload(redownloadable, secretIds, failures, onProgress)

        val applyPlan = try {
            // 같은 곡의 다른 행이 대표로 올라와 빠진 곡의 파일을 가져오지 않도록 키로 뺀다.
            val excludedKeys = unplayable.filter { it.id !in redownloaded }
                .map { SourceKey.of(it.source) }
                .toMutableSet()
            val source = accepted.copy(
                audioMedias = accepted.audioMedias
                    .filter { SourceKey.of(it.source) !in excludedKeys }
                    .map { audio -> redownloaded[audio.id]?.let { audio.withAudioFile(it) } ?: audio },
            )
            val localFiles = redownloaded.values
                .map { MigrationFile(MigrationFileKind.AUDIO, it.fileNameWithExt) }
                .toSet()
            val transferPlan = planWithout(source, target, choice, localFiles, export.isDeviceMove)

            val unavailableFiles = transfer(endpoint, token, availableEntries, transferPlan, secretIds, onProgress)

            // 받지 못한 파일이 음원이면 그 곡을 빼고, 썸네일·가사·편집본이면 그 값만 비운다.
            transferPlan.newAudioMedias
                .filter { it.appAudioFile in unavailableFiles }
                .forEach {
                    excludedKeys += SourceKey.of(it.source)
                    failures += MigrationFailure(it.name, MigrationFailureReason.TRANSFER_FAILED)
                }
            val receivedFiles = availableEntries.map { it.file }.toSet() - unavailableFiles + localFiles
            val applyPlan = planWithout(
                MigrationFiles.keepAvailable(
                    source.copy(audioMedias = source.audioMedias.filter { SourceKey.of(it.source) !in excludedKeys }),
                    receivedFiles,
                ),
                target,
                choice,
                localFiles,
                export.isDeviceMove,
            )
            failures += melodyMaterialFailures(sent, target, applyPlan, receivedFiles, unavailableFiles)
            MigrationFiles.withoutMissingEditImages(applyPlan, receivedFiles)
        } catch (e: Throwable) {
            // 반영 전에는 다시 받은 파일을 가리키는 행이 없어 두면 고아가 된다.
            withContext(NonCancellable) { deleteRedownloaded(redownloaded) }
            throw e
        }

        onProgress(MigrationProgress(MigrationStage.APPLY))
        // 커밋 직후 취소돼도 돌아오는 자리에서 CancellationException 이 난다. 반영 자체가 실패했을 때만 지운다.
        val applied = withContext(NonCancellable) {
            dataMigrationRepository.applyPlan(MigrationStagingArea.TRANSFER, applyPlan).onFailure { deleteRedownloaded(redownloaded) }
        }.getOrThrow()

        // 반영이 끝났다. 다시 받은 파일은 이미 행이 가리키므로 여기부터는 실패해도 기록만 한다.
        dataMigrationRepository.clearStaging(MigrationStagingArea.TRANSFER).onFailure { logError("임시 공간 정리 실패", it) }
        export.downloadSettings?.let { settings ->
            suspendRunCatching { audioTrackRepository.applyMigratedDownloadSettings(settings, applyPlan, applied, target) }
                .onFailure { logError("다운로드 설정 반영 실패", it) }
        }
        MigrationSummary(
            newAudioMediaCount = applyPlan.newAudioMedias.size,
            newPlaylistCount = applyPlan.newPlaylists.size,
            newMelodyProjectCount = applyPlan.melodyProjects.size,
            redownloadedCount = redownloaded.size,
            failures = failures,
        ).also { summary ->
            log("이전 완료: ${summary.logText()}")
            dataMigrationRepository.notifyFinished(endpoint, token, summary)
                .onFailure { logError("완료 알림 실패", it) }
        }
    }.onFailure {
        if (it is MigrationDeclinedException) return@onFailure log("받는 사람이 확인 화면에서 받지 않기로 함")
        logError("이전 중단", it)
    }

    private suspend fun deleteRedownloaded(redownloaded: Map<Int, DownloadedAudioFile>) {
        redownloaded.values.forEach { audioMediaRepository.deleteFileAtFullPath(it.fileFullPath) }
    }

    /** 얹은 음원이 빠진 채 들어오는 프로젝트. 알리지 않으면 다 옮겨진 줄 알고 보내는 기기의 원본을 지운다. */
    private fun melodyMaterialFailures(
        sent: MigrationSnapshot,
        target: MigrationSnapshot,
        plan: MigrationPlan,
        receivedFiles: Set<MigrationFile>,
        unavailableFiles: Set<MigrationFile>,
    ): List<MigrationFailure> {
        val arrivingCreatedTimes = (plan.melodyProjects.map { it.project } + MigrationMelodyProjects.visible(target))
            .map { it.createdTimeMillis }.toSet()
        val sourceBySentId = sent.audioMedias.associate { it.id to SourceKey.of(it.source) }
        val targetSecretIds = target.secretAudioMediaIds()
        val targetSecretKeys = target.audioMedias.filter { it.id in targetSecretIds }.map { SourceKey.of(it.source) }.toSet()
        return sent.melodyProjects.filter { it.createdTimeMillis in arrivingCreatedTimes }.mapNotNull { project ->
            val missing = MigrationMelodyProjects.materialsToReceive(project, target)
                .map { it.migrationFile }
                .filter { it == null || it !in receivedFiles }
            val songKeys = MigrationMelodyProjects.audioMediaIdsToReceive(project, target).map { sourceBySentId[it] }
            val reason = when {
                missing.any { it in unavailableFiles } -> MigrationFailureReason.MELODY_MATERIAL_TRANSFER_FAILED
                missing.isNotEmpty() -> MigrationFailureReason.MELODY_MATERIAL_MISSING_ON_SENDER
                songKeys.any { it == null || it in targetSecretKeys } -> {
                    log("얹은 곡이 끊긴 프로젝트: 오지 않은 곡=${songKeys.count { it == null }} 이 기기의 비밀 곡=${songKeys.count { it in targetSecretKeys }}")
                    MigrationFailureReason.MELODY_SONG_DISCONNECTED
                }
                else -> return@mapNotNull null
            }
            MigrationFailure(project.name, reason)
        }
    }

    private fun planWithout(
        source: MigrationSnapshot,
        target: MigrationSnapshot,
        choice: MigrationChoice,
        localFiles: Set<MigrationFile>,
        isDeviceMove: Boolean,
    ) = MigrationPlanner.plan(source, target, choice, keepsOriginalTime = isDeviceMove)
        .let { it.copy(requiredFiles = it.requiredFiles - localFiles) }

    /** 보내는 쪽 곡 id → 다시 받은 파일. 실패한 곡은 [failures] 에 더한다. */
    private suspend fun redownload(
        audioMedias: List<MigrationAudioMedia>,
        secretIds: Set<Int>,
        failures: MutableList<MigrationFailure>,
        onProgress: (MigrationProgress) -> Unit,
    ): Map<Int, DownloadedAudioFile> {
        val result = mutableMapOf<Int, DownloadedAudioFile>()
        try {
            audioMedias.forEachIndexed { index, audio ->
                onProgress(MigrationProgress(MigrationStage.REDOWNLOAD, doneCount = index, totalCount = audioMedias.size))
                audioMediaRepository.downloadAudioFile(audio.source)
                    .onSuccess { result[audio.id] = it }
                    .onFailure {
                        logError("다시 받기 실패: ${audio.logText(secretIds)}", it)
                        failures += MigrationFailure(audio.name, MigrationFailureReason.REDOWNLOAD_FAILED, it.downloadFailureCause)
                    }
            }
        } catch (e: Throwable) {
            // 돌려주기 전에 멈추면 호출자가 지울 목록을 받지 못한다.
            withContext(NonCancellable) { deleteRedownloaded(result) }
            throw e
        }
        onProgress(MigrationProgress(MigrationStage.REDOWNLOAD, audioMedias.size, audioMedias.size))
        return result
    }

    /** 받지 못한 파일을 돌려준다. 그 파일 하나의 문제가 아니면 던져서 전체를 멈춘다. */
    private suspend fun transfer(
        endpoint: MigrationEndpoint,
        token: String,
        availableEntries: List<MigrationFileEntry>,
        plan: MigrationPlan,
        secretIds: Set<Int>,
        onProgress: (MigrationProgress) -> Unit,
    ): Set<MigrationFile> {
        val entries = availableEntries.filter { it.file in plan.requiredFiles }
        val totalBytes = entries.sumOf { it.size }
        var receivedBytes = 0L
        val unavailable = mutableSetOf<MigrationFile>()
        // 청크마다 알리면 수 GB 에서 화면을 수만 번 다시 그린다.
        val reportStepBytes = maxOf(totalBytes / 100, 1)
        var reportedBytes = 0L
        fun report(doneCount: Int, received: Long, force: Boolean = false) {
            if (!force && received - reportedBytes < reportStepBytes) return
            reportedBytes = received
            onProgress(MigrationProgress(MigrationStage.TRANSFER, doneCount, entries.size, received, totalBytes))
        }

        report(0, 0, force = true)
        entries.forEachIndexed { index, entry ->
            val before = receivedBytes
            dataMigrationRepository.stageFile(MigrationStagingArea.TRANSFER, endpoint, token, entry) { received -> report(index, before + received) }
                .onFailure { error ->
                    if (error !is MigrationFileUnavailableException) throw error
                    val owner = plan.newAudioMedias.firstOrNull { it.appAudioFile == entry.file }
                    log("파일 받기 실패: ${entry.file} size=${entry.size} ${owner?.logText(secretIds).orEmpty()} ${error.message ?: error::class.simpleName}")
                    unavailable += entry.file
                }
            receivedBytes = before + entry.size
            report(index + 1, receivedBytes, force = true)
        }
        return unavailable
    }

    private fun MigrationAudioMedia.withAudioFile(file: DownloadedAudioFile) = copy(
        audioFile = MigrationAudioFile.App(file.fileNameWithExt),
        rawAudioDurationSeconds = file.durationSeconds ?: rawAudioDurationSeconds,
    )

    private fun log(message: String) {
        appLog.sendDebugLog(DebugLog(LogTag.DEVICE_TRANSFER, message))
    }

    private fun logError(message: String, error: Throwable) {
        appLog.sendErrorLog(ErrorLog(LogTag.DEVICE_TRANSFER, message, error))
    }
}
