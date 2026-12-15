package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.model.MigrationDownloadSettings
import com.kintmin.domain.device_transfer.model.MigrationExport
import com.kintmin.domain.device_transfer.model.MigrationScope
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import kotlinx.coroutines.flow.first

class ExportMigrationDataUseCase constructor(
    private val dataMigrationRepository: DataMigrationRepository,
    private val audioTrackRepository: AudioTrackRepository,
) {
    suspend operator fun invoke(scope: MigrationScope): Result<MigrationExport> = suspendRunCatching {
        val export = dataMigrationRepository.exportData(scope).getOrThrow()
        // 설정은 기기를 옮길 때만 따라간다. 곡 몇 개를 주면서 받는 기기의 기본 다운로드 자리를 바꾸지 않는다.
        if (scope !is MigrationScope.Everything) return@suspendRunCatching export
        export.copy(
            downloadSettings = MigrationDownloadSettings(
                shouldInsertAtTop = audioTrackRepository.getShouldInsertAtTopOnDownloadFlow().first(),
                playlistId = audioTrackRepository.getPlaylistIdOnDownloadFlow().first(),
            ),
        )
    }
}
