package com.kintmin.domain.backup.usecase

import com.kintmin.domain.common.suspendRunCatching
import com.kintmin.domain.data_migration.SourceKey
import com.kintmin.domain.data_migration.repository.DataMigrationRepository
import com.kintmin.domain.data_migration.secretAudioMediaIds
import com.kintmin.domain.youtube.YoutubeUrl

/** 백업으로 되돌릴 수 없는 곡 — 원본이 유튜브 주소가 아니다. 비밀 곡은 세지 않는다. */
class CountUnrestorableAudioMediasUseCase(
    private val dataMigrationRepository: DataMigrationRepository,
) {
    suspend operator fun invoke(): Result<Int> = suspendRunCatching {
        val snapshot = dataMigrationRepository.fetchSnapshot().getOrThrow()
        val secretIds = snapshot.secretAudioMediaIds()
        snapshot.audioMedias
            .filter { it.id !in secretIds }
            .distinctBy { SourceKey.of(it.source) }
            .count { YoutubeUrl.videoIdOf(it.source) == null }
    }
}
