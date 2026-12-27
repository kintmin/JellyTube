package com.kintmin.data.local_db.model

import androidx.room.Entity

/** 받은 뱃지. 같은 뱃지는 한 번만 받는다. */
@Entity(tableName = "EARNED_BADGE", primaryKeys = ["achievement", "level"])
data class EarnedBadgeEntity(
    // Achievement 의 name 문자열.
    val achievement: String,
    val level: Int,
    val earnedAt: Long,
)
