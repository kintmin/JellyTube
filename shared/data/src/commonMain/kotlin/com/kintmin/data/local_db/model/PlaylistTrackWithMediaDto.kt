package com.kintmin.data.local_db.model

import androidx.room.Embedded
import androidx.room.Relation

/**
 * 담긴 곡만 보는 자리가 쓴다. [PlaylistTrackFullDto] 와 달리 `PLAYLIST` 를 걸지 않으므로,
 * 플레이리스트의 곡 수나 이름이 바뀌어도 이 쿼리는 다시 돌지 않는다.
 */
data class PlaylistTrackWithMediaDto(
    @Embedded val playlistTrackEntity: PlaylistTrackEntity,

    @Relation(
        parentColumn = "audioMediaId",
        entityColumn = "id"
    )
    val audioMediaEntity: AudioMediaEntity,
)
