package com.kintmin.data.local_db.model

/** 목록에 보일 프로젝트. 악보는 용량이 커 여기서 읽지 않는다. */
data class MelodyProjectSummaryDto(
    val id: Int,
    val name: String,
    val changedTime: Long,
    val savedTime: Long?,
    val audioMediaId: Int?,
)

internal val MelodyProjectSummaryDto.isUnfinished: Boolean
    get() = isUnfinishedMelody(audioMediaId = audioMediaId, savedTime = savedTime, changedTime = changedTime)
