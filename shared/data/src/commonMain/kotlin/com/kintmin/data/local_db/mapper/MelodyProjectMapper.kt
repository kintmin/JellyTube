package com.kintmin.data.local_db.mapper

import com.kintmin.data.local_db.converter.MelodyScoreJson
import com.kintmin.data.local_db.model.MelodyProjectEntity
import com.kintmin.data.local_db.model.isUnfinished
import com.kintmin.domain.common.toLocalDateTime
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore

/** 읽을 수 없는 악보면 null. 빈 악보로 열면 자동 저장이 원래 내용을 덮어쓴다. */
internal fun MelodyProjectEntity.toDomainOrNull(): MelodyProject? {
    return MelodyProject(
        id = id,
        name = name,
        score = MelodyScoreJson.decode(scoreJson) ?: return null,
        createdTime = createdTime.toLocalDateTime(),
        changedTime = changedTime.toLocalDateTime(),
        audioMediaId = audioMediaId,
        isUnfinished = isUnfinished,
    )
}

internal fun MelodyProjectEntity.toSummary(score: MelodyScore?) = MelodyProjectSummary(
    id = id,
    name = name,
    score = score,
    changedTime = changedTime.toLocalDateTime(),
    audioMediaId = audioMediaId,
    isUnfinished = isUnfinished,
)
