package com.kintmin.presentation.ui.ear_training.custom_practice_list

import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.ui.ear_training.common.kindName
import com.kintmin.presentation.ui.ear_training.training.choiceTexts

internal const val CUSTOM_PRACTICE_NAME = "직접 만든 연습"

/** 목록에서 연습을 알아보게 하는 글. 묻는 소리와 푸는 조건이다. */
internal val CustomPractice.summary: String
    get() {
        val names = questions.choiceTexts.map { it.name }
        val isAskingAll = names.size == questions.soundKind?.questions?.choiceNames?.size
        val conditions = listOfNotNull(
            (questions as? LessonQuestions.Intervals)?.level?.playingLabel,
            listenLimit?.let { "${listenLimitLabelOf(it)} 듣기" },
            "${questionCount}문제",
        )
        return "${questions.kindName}: ${if (isAskingAll) "모두" else names.joinToString()}\n${conditions.joinToString()}"
    }

/** 두 음을 들려주는 방식. */
internal val EarTestLevel.playingLabel: String
    get() = when (this) {
        EarTestLevel.BEGINNER -> "차례로"
        EarTestLevel.INTERMEDIATE -> "차례로 들려준 뒤 함께"
        EarTestLevel.ADVANCED -> "함께만"
    }

internal fun listenLimitLabelOf(limit: Int?): String = when (limit) {
    null -> "제한 없이"
    1 -> "한 번만"
    2 -> "두 번까지"
    else -> "${limit}번까지"
}
