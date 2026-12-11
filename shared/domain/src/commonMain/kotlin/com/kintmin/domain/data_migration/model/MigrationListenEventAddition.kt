package com.kintmin.domain.data_migration.model

import com.kintmin.domain.listening_stats.model.ListenStartReason

/**
 * 받는 기기에 넣을 들은 기록. 받는 쪽에 자리가 없는 곡·플레이리스트는 비워 둔다 — 지워진 것과 같은 모양이다.
 *
 * [isSecret] 은 곡 칸이 빈 기록에만 뜻이 있다. 곡이 있는 기록은 받는 기기에서 그 곡이 비밀인지로 다시 정한다.
 */
data class MigrationListenEventAddition(
    val startedAtMillis: Long,
    val audioMedia: MigrationRef?,
    val playlist: MigrationRef?,
    val listenedMillis: Long,
    val startReason: ListenStartReason,
    val isSecret: Boolean,
)
