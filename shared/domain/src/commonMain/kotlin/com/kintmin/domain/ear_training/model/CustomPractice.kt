package com.kintmin.domain.ear_training.model

/** 사용자가 만든 연습. [createdAtMillis] 가 같으면 같은 연습이다. [listenLimit] 은 한 문제를 들을 수 있는 횟수이고, null 이면 제한이 없다. */
data class CustomPractice(
    val createdAtMillis: Long,
    val name: String,
    val questions: LessonQuestions,
    val listenLimit: Int?,
    val questionCount: Int,
)
