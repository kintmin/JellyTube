package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.growthMillimeters
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.nextAskedQuestion

/**
 * 트레이닝 한 번. [asked] 는 묻고 있거나 방금 답한 문제다. 답하면 [run] 이 곧바로 다음 문제를 가리키므로, 보이는 문제가 새 소리를 둘
 * 중에 고르는 것인지는 [isIntroductory] 로 따로 든다. [previousGrowth] 는 시작하기 전에 바다 생물이 자란 길이이고, 아직 읽지
 * 못했으면 null 이다. [training] 은 이번에 푼 것까지 셈한 트레이닝이고, 끝나야 있다. [newBadges] 는 이번에 받은 뱃지이고, 마찬가지로
 * 끝나야 있다.
 */
data class TrainingRunUiState(
    val run: TrainingRun,
    val isDaily: Boolean,
    val startedAtMillis: Long,
    val asked: AskedQuestion = nextAskedQuestion(run.nextQuestions, previous = null),
    val isIntroductory: Boolean = run.isIntroductory,
    val previousGrowth: SeaCreatureGrowth? = null,
    val training: Training? = null,
    val newBadges: List<Badge> = emptyList(),
) {
    /** 이 단계에서 답한 것. 둘 중에 고른 것은 통과에 세지 않아, 섞어서 고르기부터 새로 센다. */
    val stepResults: List<Boolean> get() = if (isIntroductory) run.results else run.scoredResults

    /** 이번에 맞힌 것까지 더해 자란 길이. */
    val growth: SeaCreatureGrowth? get() = previousGrowth?.grownBy(run.growthMillimeters)

    /** 오늘의 연습에서 이어서 할 것. */
    val nextTask: TrainingTask? get() = training?.dailyTasks?.firstOrNull()?.takeIf { isDaily }
}
