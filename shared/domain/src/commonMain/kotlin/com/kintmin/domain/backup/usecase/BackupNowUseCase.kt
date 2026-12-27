package com.kintmin.domain.backup.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.BackupFailureReason
import com.kintmin.domain.backup.model.BackupFolderNotRegisteredException
import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.model.BackupOutcome
import com.kintmin.domain.backup.repository.BackupRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationFile
import com.kintmin.domain.device_transfer.model.MigrationFileKind
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.log.AppLog
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import kotlinx.coroutines.flow.first

class BackupNowUseCase(
    private val backupRepository: BackupRepository,
    private val dataMigrationRepository: DataMigrationRepository,
    private val audioMediaRepository: AudioMediaRepository,
    private val audioTrackRepository: AudioTrackRepository,
    private val recordBackupFailureUseCase: RecordBackupFailureUseCase,
    private val appLog: AppLog,
) {
    suspend operator fun invoke(nowMillis: Long): Result<BackupOutcome> = suspendRunCatching {
        if (backupRepository.getStatusFlow().first().folder == null) throw BackupFolderNotRegisteredException()
        val snapshot = dataMigrationRepository.fetchSnapshot().getOrThrow()
        if (snapshot.audioMedias.isEmpty() && snapshot.answeredQuestions.isEmpty() && snapshot.customPractices.isEmpty() &&
            snapshot.melodyProjects.isEmpty()
        ) {
            log("음원도 뮤직랩의 기록과 연습도 멜로디 프로젝트도 없어 백업을 쓰지 않음")
            return@suspendRunCatching BackupOutcome.SKIPPED_EMPTY
        }
        val lyrics = snapshot.audioMedias.mapNotNull { it.lyricFileName }.distinct().mapNotNull { name ->
            val path = dataMigrationRepository.resolveFilePath(MigrationFile(MigrationFileKind.LYRIC, name)).getOrNull()
            val text = path?.let { audioMediaRepository.getLyrics(it).getOrNull() }
            if (text == null) log("가사 파일을 읽지 못해 백업에서 뺌: $name")
            text?.let { name to it }
        }.toMap()
        val melodyDeviceAudios = snapshot.melodyProjects.flatMap { it.score.materials }.filterIsInstance<MelodyMaterial.DeviceAudio>()
        val melodyDeviceAudioSha256 = melodyDeviceAudios.map { it.uri }.distinct().mapNotNull { uri ->
            val sha256 = dataMigrationRepository.computeDeviceAudioSha256(uri).getOrNull()
            if (sha256 == null) log("멜로디 프로젝트의 기기 음원을 읽지 못함: $uri")
            sha256?.let { uri to it }
        }.toMap()
        val content = BackupContent(
            snapshot = snapshot,
            downloadSettings = MigrationDownloadSettings(
                shouldInsertAtTop = audioTrackRepository.getShouldInsertAtTopOnDownloadFlow().first(),
                playlistId = audioTrackRepository.getPlaylistIdOnDownloadFlow().first(),
            ),
            lyrics = lyrics,
            createdAtMillis = nowMillis,
            melodyDeviceAudioSha256 = melodyDeviceAudioSha256,
        )
        val writtenBytes = backupRepository.write(content).getOrElse { error ->
            val reason = if (error is BackupFolderUnavailableException) {
                BackupFailureReason.FOLDER_UNAVAILABLE
            } else {
                BackupFailureReason.WRITE_FAILED
            }
            recordBackupFailureUseCase(nowMillis, reason)
            throw error
        }
        backupRepository.recordSuccess(nowMillis, writtenBytes).getOrThrow()
        log("백업 완료: ${writtenBytes}B")
        BackupOutcome.WRITTEN
    }.onFailure {
        logError("백업 실패", it)
    }

    private fun log(message: String) {
        appLog.sendDebugLog(DebugLog("BackupNowUseCase", message))
    }

    private fun logError(message: String, error: Throwable) {
        appLog.sendErrorLog(ErrorLog("BackupNowUseCase", message, error))
    }
}
