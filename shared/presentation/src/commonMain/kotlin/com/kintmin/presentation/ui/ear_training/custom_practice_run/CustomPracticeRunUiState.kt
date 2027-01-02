package com.kintmin.presentation.ui.ear_training.custom_practice_run

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.domain.ear_training.rule.growthMillimeters
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.nextAskedQuestion

/**
 * 직접 만든 연습 한 번. [asked] 는 묻고 있거나 방금 답한 문제이고, [answers] 는 지금까지 답한 것이다. [listenCount] 는 이 문제를 들은
 * 횟수다. [previousGrowth] 는 시작하기 전에 바다 생물이 자란 길이다. [newBadges] 는 [isFinished] 여야 있다.
 */
data class CustomPracticeRunUiState(
    val practice: CustomPractice,
    val startedAtMillis: Long,
    val previousGrowth: SeaCreatureGrowth,
    val answers: List<HeardSound> = emptyList(),
    val asked: AskedQuestion = nextAskedQuestion(practice.questions, previous = null),
    val listenCount: Int = 0,
    val isFinished: Boolean = false,
    val newBadges: List<Badge> = emptyList(),
) {
    /** [name] 을 듣고 [chosenName] 으로 답했다. */
    data class HeardSound(val name: String, val chosenName: String)

    val hitCount: Int get() = answers.count { it.name == it.chosenName }

    val isOver: Boolean get() = answers.size >= practice.questionCount

    /** 답하는 동안 더 들을 수 있는 횟수. 제한이 없으면 null 이다. */
    val listensLeft: Int? get() = practice.listenLimit?.takeIf { asked.state.phase == Phase.ANSWERING }?.let { it - listenCount }

    /** 이번에 맞힌 것까지 더해 자란 길이. */
    val growth: SeaCreatureGrowth
        get() {
            val session = AnsweredSession(startedAtMillis, EarTrainingMode.CUSTOM_PRACTICE, lesson = null, answers.size, hitCount)
            return previousGrowth.grownBy(session.growthMillimeters)
        }

    /** 이번에 맞힌 만큼 자라는 차례. */
    val growthTimeline: GrowthTimeline? get() = GrowthTimeline.of(previousGrowth, growth, hitCount)
}
