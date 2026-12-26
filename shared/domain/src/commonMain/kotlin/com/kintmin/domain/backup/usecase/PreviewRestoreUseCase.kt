package com.kintmin.domain.backup.usecase

import com.kintmin.domain.audio_media.rule.DownloadSizeEstimate
import com.kintmin.domain.audio_media.rule.SourceKey
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.RestorePreview
import com.kintmin.domain.backup.rule.withExistingDeviceAudioSources
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.MigrationAudioFile
import com.kintmin.domain.device_transfer.model.MigrationAudioMedia
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.audio_media.rule.RedownloadSource

class PreviewRestoreUseCase(
    private val dataMigrationRepository: DataMigrationRepository,
) {
    /** [canLinkDeviceAudio] 가 거짓이면 기기 곡도 원본 주소로만 나눈다. 복원에서 이을 수 없기 때문이다. */
    suspend operator fun invoke(backup: BackupContent, canLinkDeviceAudio: Boolean): Result<RestorePreview> = suspendRunCatching {
        val target = dataMigrationRepository.fetchSnapshot().getOrThrow()
        val targetKeys = target.audioMedias.map { SourceKey.of(it.source) }.toSet()
        val audios = backup.snapshot.withExistingDeviceAudioSources(target).audioMedias.distinctBy { SourceKey.of(it.source) }
        val (existing, incoming) = audios.partition { SourceKey.of(it.source) in targetKeys }
        // 기기 파일이 있는지는 파일을 끝까지 읽어 봐야 알아서 복원할 때 확인한다.
        val (deviceAudios, others) = incoming.partition { canLinkDeviceAudio && it.audioFile is MigrationAudioFile.Device }
        val (redownload, notRestorable) = others.partition { it.isRedownloadable }
        val deviceAudioRedownloadable = deviceAudios.filter { it.isRedownloadable }
        RestorePreview(
            createdAtMillis = backup.createdAtMillis,
            totalCount = audios.size,
            alreadyOnDeviceCount = existing.size,
            redownloadCount = redownload.size,
            deviceAudioCount = deviceAudios.size,
            deviceAudioRedownloadableCount = deviceAudioRedownloadable.size,
            notRestorableCount = notRestorable.size,
            estimatedDownloadBytes = (redownload + deviceAudioRedownloadable)
                .sumOf { DownloadSizeEstimate.bytesFor(it.rawAudioDurationSeconds) },
            answeredQuestionCount = backup.snapshot.answeredQuestions.size,
        )
    }

    private val MigrationAudioMedia.isRedownloadable get() = RedownloadSource.isRedownloadable(source)
}
