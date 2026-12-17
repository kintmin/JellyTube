package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** 원본 음원에서 읽은 노래 음표. 음원 하나에 최대 하나다(1:1). 모양은 [com.kintmin.data.local_db.converter.PitchNotesJson] 이 정한다. */
@Entity(
    tableName = "KARAOKE_PITCH",
    foreignKeys = [
        ForeignKey(
            entity = AudioMediaEntity::class,
            parentColumns = ["id"],
            childColumns = ["audioMediaId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class KaraokePitchEntity(
    @PrimaryKey val audioMediaId: Int,
    val notesJson: String,
)
