package com.kintmin.domain.device_transfer.model

/** 뮤직랩에서 답한 문제 하나. 이름들은 저장된 글자 그대로다. 이 앱이 모르는 과의 기록도 잃지 않는다. */
data class MigrationAnsweredQuestion(
    val answeredAtMillis: Long,
    val sessionStartedAtMillis: Long,
    val mode: String,
    val lesson: String?,
    val choices: String,
    val answer: String,
    val chosen: String,
    val elapsedMillis: Long,
    val soundKind: String? = null,
)
