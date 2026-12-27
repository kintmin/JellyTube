package com.kintmin.domain.backup.usecase

import com.kintmin.domain.audio_media.rule.SourceKey
import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.device_transfer.repository.DataMigrationRepository
import com.kintmin.domain.audio_media.rule.RedownloadSource

/** 백업으로 되돌릴 수 없는 곡 — 원본이 유튜브 주소가 아니다. 비밀 곡도 백업에 실리므로 함께 센다. */
class CountUnrestorableAudioMediasUseCase(
    private val dataMigrationRepository: DataMigrationRepository,
) {
    suspend operator fun invoke(): Result<Int> = suspendRunCatching {
        dataMigrationRepository.fetchSnapshot().getOrThrow()
            .audioMedias
            .distinctBy { SourceKey.of(it.source) }
            .count { !RedownloadSource.isRedownloadable(it.source) }
    }
}
