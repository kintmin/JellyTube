package com.kintmin.domain.data_migration.model

data class MigrationStep(
    val createdTimeMillis: Long,
    val stepSensor: Long,
    val timeZoneId: String? = null,
)
