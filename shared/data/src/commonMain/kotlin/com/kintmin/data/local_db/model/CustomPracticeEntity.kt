package com.kintmin.data.local_db.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 사용자가 만든 연습. [createdAt] 이 고유한 것은 같은 백업·이전을 두 번 받아도 겹쳐 늘지 않게 하기 위해서다. */
@Entity(tableName = "CUSTOM_PRACTICE")
data class CustomPracticeEntity(
    @PrimaryKey val createdAt: Long,
    val name: String,
    // SoundKind 의 name 문자열.
    val soundKind: String,
    // 묻는 소리의 이름을 쉼표로 이은 것.
    val choices: String,
    // 두 음을 들려주는 방식인 EarTestLevel 의 name 문자열. 음정이 아니면 null 이다.
    val level: String?,
    // 한 문제를 들을 수 있는 횟수. 제한이 없으면 null 이다.
    val listenLimit: Int?,
    val questionCount: Int,
)
