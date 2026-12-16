package com.kintmin.data.local_db.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kintmin.domain.playlist.rule.PlaylistTextLimit
import kotlin.time.Clock

@Entity(tableName = "PLAYLIST")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val audioMediaCount: Int,
    val rawPlayTimeDuration: Long,
    val rawCreatedTime: Long = Clock.System.now().toEpochMilliseconds(),
    val imageFileNameWithExt: String? = null,
    val isCustomImage: Boolean,
    // 0 = base playlist(전체/미분류)와 "아직 순서를 바꾼 적 없는" 항목의 기본값.
    // 사용자가 순서를 변경하면 그 대상 항목들에 1부터 재부여되어 base(0) 뒤로 정렬된다.
    @ColumnInfo(defaultValue = "0") val sequence: Int = 0,
    // 시스템 플레이리스트 판별용 종류. PlaylistType(TOTAL/UNCATEGORIZED/FAVORITE/USER)의 name 문자열.
    @ColumnInfo(defaultValue = "'USER'") val type: String = "USER",
)

/** 유튜브·다른 기기 어느 출처도 길이를 보장하지 않아 넣기 전에 자른다. */
internal fun PlaylistEntity.clampText(): PlaylistEntity = copy(
    name = PlaylistTextLimit.clampTitle(name),
    description = PlaylistTextLimit.clampDescription(description),
)
