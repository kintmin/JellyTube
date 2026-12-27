package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 뮤직랩에서 답한 문제 하나. [answeredAt] 이 고유한 것은 같은 백업·이전을 두 번 받아도 겹쳐 늘지 않게 하기 위해서다. */
@Entity(tableName = "ANSWERED_QUESTION")
data class AnsweredQuestionEntity(
    @PrimaryKey val answeredAt: Long,
    val sessionStartedAt: Long,
    // EarTrainingMode 의 name 문자열.
    val mode: String,
    // EarLesson 의 name 문자열. 직접 만든 연습이면 null 이다.
    val lesson: String?,
    // 놓였던 보기의 이름을 쉼표로 이은 것.
    val choices: String,
    val answer: String,
    val chosen: String,
    val elapsedMs: Long,
    // SoundKind 의 name 문자열. 직접 만든 연습에만 있다. 과가 있으면 과가 말한다.
    val soundKind: String? = null,
)
