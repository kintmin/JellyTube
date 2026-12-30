package com.kintmin.domain.device_transfer.model

import com.kintmin.domain.melody_studio.model.MelodyScore

/** 멜로디 만들기의 프로젝트. [createdTimeMillis] 가 같으면 같은 프로젝트로 본다. */
data class MigrationMelodyProject(
    val name: String,
    val score: MelodyScore,
    val createdTimeMillis: Long,
    val changedTimeMillis: Long,
    val savedTimeMillis: Long?,
    val audioMediaId: Int?,
    /** 이 기기의 DB 에서 읽은 것에만 있다. 기기 사이로는 옮기지 않는다. */
    val id: Int? = null,
)
