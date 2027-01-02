package com.kintmin.presentation.ui.ear_training.choice_exam_run

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.domain.ear_training.rule.choiceExamScoreOf
import com.kintmin.domain.ear_training.rule.growthMillimeters

/**
 * 듣고 고르기 시험 한 번. [questions] 에는 낼 문제가 모두 있고, 앞에서부터 [answeredCount] 개에 답했다. 맞고 틀린 것은 모두
 * 답한 뒤에만 보인다. [previousGrowth] 와 [previousBest] 는 시작하기 전의 것이고, 점수를 받은 적이 없으면 0 이다. [replayed]
 * 는 결과에서 다시 들려주고 있는 문제의 차례다.
 */
data class ChoiceExamRunUiState(
    val stage: Int,
    val questions: List<ExamQuestion>,
    val startedAtMillis: Long,
    val answeredCount: Int = 0,
    val previousGrowth: SeaCreatureGrowth? = null,
    val previousBest: Int = 0,
    val replayed: Int? = null,
    val newBadges: List<Badge> = emptyList(),
) {
    val isFinished: Boolean get() = answeredCount == questions.size

    val current: ExamQuestion get() = questions[answeredCount]

    /** 묻는 것이 앞 문제와 다르면 듣기 전에 무엇을 묻는지 알린다. */
    val startsKind: Boolean get() = questions.getOrNull(answeredCount - 1)?.lesson != current.lesson

    val correctCount: Int get() = questions.count { it.asked.state.isCorrect }

    val score: Int get() = choiceExamScoreOf(correctCount)

    /** 이번에 맞힌 것까지 더해 자란 길이. */
    val growth: SeaCreatureGrowth?
        get() {
            val session = AnsweredSession(
                startedAtMillis = startedAtMillis,
                mode = EarTrainingMode.CHOICE_EXAM,
                lesson = questions.first().lesson,
                questionCount = answeredCount,
                correctCount = correctCount,
            )
            return previousGrowth?.grownBy(session.growthMillimeters)
        }

    /** 이번에 맞힌 만큼 자라는 차례. */
    val growthTimeline: GrowthTimeline? get() = GrowthTimeline.of(previousGrowth, growth, correctCount)
}
