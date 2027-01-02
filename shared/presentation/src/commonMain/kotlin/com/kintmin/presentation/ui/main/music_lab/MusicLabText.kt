package com.kintmin.presentation.ui.main.music_lab

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.PracticeStreak
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.presentation.ui.ear_training.arcade.MIX_TITLE
import com.kintmin.presentation.ui.ear_training.arcade.arcadeBestText
import com.kintmin.presentation.ui.ear_training.training.passedTextOf
import com.kintmin.presentation.ui.ear_training.training.title

/** [best] 가 null 이면 한 번도 하지 않은 것이라, 언제 끝나는지부터 알린다. */
internal fun arcadeDescriptionOf(best: Int?): String =
    if (best == null) "세 번 틀릴 때까지" else "$MIX_TITLE, ${arcadeBestText(best)}"

/** 지금 시작하면 푸는 것. */
internal val Training.startText: String get() = dailyTasks.firstOrNull()?.title ?: "오늘 할 연습이 남아 있지 않습니다"

/** 지금 시작하는 것 말고 오늘 더 남은 것. 없으면 null 이다. */
internal val Training.moreText: String? get() = (dailyTasks.size - 1).takeIf { it > 0 }?.let { "외 ${it}개" }

internal val Training.courseText: String? get() = passedTextOf(EarLesson.entries, progresses)

internal val Training.noteText: String? get() = confusedPairs.size.takeIf { it > 0 }?.let { "헷갈린 짝 ${it}개" }

/** 이어서 연습한 날. 아직 없으면 null 이다. */
internal val PracticeStreak.text: String?
    get() = when {
        days > 0 && !isTodayDone -> "오늘 하면 ${days + 1}일째"
        days > 1 -> "${days}일째 이어서 연습"
        else -> null
    }
