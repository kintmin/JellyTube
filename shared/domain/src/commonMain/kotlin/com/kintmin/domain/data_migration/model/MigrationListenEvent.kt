package com.kintmin.domain.data_migration.model

import com.kintmin.domain.listening_stats.model.ListenStartReason

/** 들은 기록 한 줄. id 는 보내는 기기의 것이다. 곡이나 플레이리스트가 지워진 기록은 그 칸이 비어 있다. */
data class MigrationListenEvent(
    val startedAtMillis: Long,
    val audioMediaId: Int?,
    val playlistId: Int?,
    val listenedMillis: Long,
    val startReason: ListenStartReason,
    val isSecret: Boolean,
)
