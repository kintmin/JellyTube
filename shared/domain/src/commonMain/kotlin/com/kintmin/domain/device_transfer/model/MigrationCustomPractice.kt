package com.kintmin.domain.device_transfer.model

/** 뮤직랩에서 직접 만든 연습. 이름들은 저장된 글자 그대로다. */
data class MigrationCustomPractice(
    val createdAtMillis: Long,
    val name: String,
    val soundKind: String,
    val choices: String,
    val level: String?,
    val listenLimit: Int?,
    val questionCount: Int,
)
