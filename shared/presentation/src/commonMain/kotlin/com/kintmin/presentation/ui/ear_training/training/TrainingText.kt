package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingGoal
import com.kintmin.domain.ear_training.model.TrainingTask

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

internal const val TRAINING_INTRODUCTION = "단계를 따라 소리를 하나씩 배웁니다"

/** 트레이닝에 들어가기 전에 보는 한 줄. */
internal val Training.entryText: String
    get() = when {
        progresses.isEmpty() && confusedPairs.isEmpty() -> TRAINING_INTRODUCTION
        dailyTasks.isEmpty() -> "오늘 할 연습이 남아 있지 않습니다"
        else -> dailyTasks.groupBy { it.kindName }.entries.joinToString(prefix = "오늘의 연습: ") { (kind, tasks) -> "$kind ${tasks.size}개" }
    }

/** 다음 복습까지 남은 날 [days] 를 부르는 말. */
internal fun dayTextOf(days: Int): String = when {
    days <= 0 -> "오늘"
    days == 1 -> "내일"
    else -> "${days}일 뒤"
}

/** 과를 통과하는 기준. */
internal val TrainingGoal.passText: String get() = "최근 ${window}문제 중 ${required}개를 맞히면 통과합니다."
