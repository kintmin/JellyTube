package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 기준을 넘긴 트레이닝 한 판. [passedAt] 이 고유한 것은 같은 백업·이전을 두 번 받아도 겹쳐 늘지 않게 하기 위해서다. */
@Entity(tableName = "PASSED_TRAINING")
data class PassedTrainingEntity(
    @PrimaryKey val passedAt: Long,
    // EarTrainingMode 의 name 문자열.
    val mode: String,
    // EarLesson 의 name 문자열.
    val lesson: String,
    // 헷갈린 짝을 연습한 판이면 두 소리의 이름을 쉼표로 이은 것, 아니면 빈 문자열.
    val choices: String,
)
