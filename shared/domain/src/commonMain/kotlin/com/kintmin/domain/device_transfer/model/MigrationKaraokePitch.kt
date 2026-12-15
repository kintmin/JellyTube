package com.kintmin.domain.device_transfer.model

/** [notesJson] 의 모양은 저장하는 쪽(data)이 정하고, 이전은 그대로 나른다. */
data class MigrationKaraokePitch(
    val audioMediaId: Int,
    val notesJson: String,
)
