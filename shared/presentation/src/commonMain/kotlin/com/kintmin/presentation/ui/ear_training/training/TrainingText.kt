package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.TrainingGoal
import com.kintmin.domain.ear_training.model.TrainingTask

/** 배우는 차례를 보는 곳의 이름. */
internal const val COURSE_NAME = "과정"

internal val TrainingTask.title: String
    get() = when (this) {
        is TrainingTask.Lesson, is TrainingTask.Review -> lesson.text.title
        is TrainingTask.Pair -> lesson.pairTitleOf(choices)
    }

internal val TrainingTask.kindName: String
    get() = when (this) {
        is TrainingTask.Lesson -> "새 과"
        is TrainingTask.Review -> "복습"
        is TrainingTask.Pair -> "헷갈린 짝"
    }

/** [lessons] 를 어디까지 통과했는지. 시작하지 않았으면 null 이다. */
internal fun passedTextOf(lessons: List<EarLesson>, progresses: Map<EarLesson, LessonProgress>): String? =
    lessons.count { it in progresses }.takeIf { it > 0 }?.let { "${lessons.size}과 중 ${it}과" }

/** 다음 복습까지 남은 날 [days] 를 부르는 말. */
internal fun dayTextOf(days: Int): String = when {
    days <= 0 -> "오늘"
    days == 1 -> "내일"
    else -> "${days}일 뒤"
}

internal val TrainingGoal.passText: String get() = "최근 ${window}문제 중 ${required}개를 맞히면 통과합니다."
