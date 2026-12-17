package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 한 번 들은 기록. [playlistId] 는 그때 틀던 플레이리스트이고 플레이리스트의 구성과 무관하다.
 *
 * 곡이나 플레이리스트가 지워지면 그 칸만 비고 행은 남는다 — 다른 쪽 집계와 전체 감상 시간을 지킨다.
 * [startedAt] 이 고유한 것은 같은 백업·이전을 두 번 받아도 겹쳐 늘지 않게 하기 위해서다.
 */
@Entity(
    tableName = "LISTEN_EVENT",
    foreignKeys = [
        ForeignKey(
            entity = AudioMediaEntity::class,
            parentColumns = ["id"],
            childColumns = ["audioMediaId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["startedAt"], unique = true),
        Index(value = ["isSecret", "startedAt"]),
        Index(value = ["audioMediaId", "isSecret", "startedAt"]),
        Index(value = ["playlistId"]),
    ],
)
data class ListenEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val audioMediaId: Int?,
    val playlistId: Int?,
    val startedAt: Long,
    val listenedMs: Long,
    // ListenStartReason 의 name 문자열.
    val startReason: String,
    val isSecret: Boolean,
)
