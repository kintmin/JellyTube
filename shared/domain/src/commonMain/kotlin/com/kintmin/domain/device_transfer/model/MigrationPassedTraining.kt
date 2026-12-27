package com.kintmin.domain.device_transfer.model

/** 기준을 넘긴 트레이닝 한 판. 이름들은 저장된 글자 그대로다. */
data class MigrationPassedTraining(
    val passedAtMillis: Long,
    val mode: String,
    val lesson: String,
    val choices: String,
)
