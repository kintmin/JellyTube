package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** 플레이리스트 표지를 꾸민 편집 문서. 플레이리스트 하나에 최대 하나다(1:1). */
@Entity(
    tableName = "PLAYLIST_THUMBNAIL_EDIT",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PlaylistThumbnailEditEntity(
    @PrimaryKey val playlistId: Int,
    val documentJson: String,
)
