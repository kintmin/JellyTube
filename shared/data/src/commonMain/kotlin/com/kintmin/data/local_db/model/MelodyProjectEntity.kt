package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 멜로디 만들기의 프로젝트. 곡으로 저장하기 전에도 있고, 곡을 지워도 남아 [audioMediaId] 만 빈다.
 *
 * [scoreJson] 의 모양은 [com.kintmin.data.local_db.converter.MelodyScoreJson] 이 정한다.
 */
@Entity(
    tableName = "MELODY_PROJECT",
    foreignKeys = [
        ForeignKey(
            entity = AudioMediaEntity::class,
            parentColumns = ["id"],
            childColumns = ["audioMediaId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["audioMediaId"])],
)
data class MelodyProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val scoreJson: String,
    val createdTime: Long,
    /** 이름이나 악보가 실제로 달라진 마지막 시각. */
    val changedTime: Long,
    /** 마지막으로 곡으로 저장한 내용을 읽은 시각. [changedTime] 이 이보다 뒤면 저장하지 않은 변경이 있다. */
    val savedTime: Long? = null,
    val audioMediaId: Int? = null,
)

/** 곡으로 저장하지 않았거나, 저장한 뒤에 더 고쳤다. */
internal val MelodyProjectEntity.isUnfinished: Boolean
    get() = isUnfinishedMelody(audioMediaId = audioMediaId, savedTime = savedTime, changedTime = changedTime)

internal fun isUnfinishedMelody(audioMediaId: Int?, savedTime: Long?, changedTime: Long): Boolean =
    audioMediaId == null || (savedTime != null && changedTime > savedTime)
