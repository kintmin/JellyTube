package com.kintmin.presentation.ui.ear_training.training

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

/** 다음 복습까지 남은 날 [days] 를 부르는 말. */
internal fun dayTextOf(days: Int): String = when {
    days <= 0 -> "오늘"
    days == 1 -> "내일"
    else -> "${days}일 뒤"
}

internal val TrainingGoal.passText: String get() = "최근 ${window}문제 중 ${required}개를 맞히면 통과합니다."
