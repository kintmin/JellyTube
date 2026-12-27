package com.kintmin.domain.melody_studio.model

import kotlinx.datetime.LocalDateTime

data class MelodyProject(
    val id: Int,
    val name: String,
    val score: MelodyScore,
    val createdTime: LocalDateTime,
    /** 이름이나 악보가 실제로 달라진 마지막 시각. */
    val changedTime: LocalDateTime,
    /** 이 프로젝트를 곡으로 저장한 결과. 아직 저장하지 않았거나 그 곡을 지웠으면 null. */
    val audioMediaId: Int?,
    /** 곡으로 저장하지 않았거나, 저장한 뒤에 더 고쳤다. */
    val isUnfinished: Boolean,
)
