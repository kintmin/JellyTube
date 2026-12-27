package com.kintmin.domain.device_transfer.model

/** 받은 뱃지. [achievement] 는 저장된 글자 그대로다. */
data class MigrationEarnedBadge(
    val achievement: String,
    val level: Int,
    val earnedAtMillis: Long,
)
