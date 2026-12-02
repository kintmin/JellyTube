package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * 곡 썸네일을 꾸민 편집 문서. 곡 하나에 최대 하나다(1:1).
 *
 * 곡을 지우면 함께 지워진다(CASCADE). 플레이리스트 쪽은 테이블이 따로다 — 한 테이블에 두 종류를
 * 담으면 어느 쪽 외래키도 걸 수 없어 대상이 사라진 문서가 남는다.
 */
@Entity(
    tableName = "AUDIO_MEDIA_THUMBNAIL_EDIT",
    foreignKeys = [
        ForeignKey(
            entity = AudioMediaEntity::class,
            parentColumns = ["id"],
            childColumns = ["audioMediaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class AudioMediaThumbnailEditEntity(
    @PrimaryKey val audioMediaId: Int,
    val documentJson: String,
)
