package com.kintmin.data.local_db.model

/** [AnsweredQuestionEntity] 를 한 판마다 모은 것. [lesson] 은 그 판에서 답한 과 가운데 하나이고, 과가 없으면 null 이다. */
data class AnsweredSessionDto(
    val sessionStartedAt: Long,
    val mode: String,
    val lesson: String?,
    val questionCount: Int,
    val correctCount: Int,
)
