package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.goal
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.question.statusDescriptionOf
import com.kintmin.presentation.ui.ear_training.training.kindName
import com.kintmin.presentation.ui.ear_training.training.passText
import com.kintmin.presentation.ui.ear_training.training.text

/** 둘 중에 고르기를 거친 과만 '섞어서' 라고 부른다. */
private val TrainingRunUiState.isMixing: Boolean get() = run.scoredResults.size < run.results.size && !isIntroductory

internal val TrainingRunUiState.stepName: String
    get() {
        val step = when {
            run.task !is TrainingTask.Lesson -> run.task.kindName
            isIntroductory -> "둘 중에 고르기"
            isMixing -> "섞어서 고르기"
            else -> "연습".takeIf { dailyOrder == null }
        }
        return listOfNotNull(dailyOrder?.run { "오늘의 연습 $order/$count" }, step).joinToString()
    }

/** [isSpoken] 이면 화면 낭독기가 읽을 글이다. */
internal fun TrainingRunUiState.statusDescriptionOf(isSpoken: Boolean): String {
    val description = asked.statusDescriptionOf(run.task.lesson.text.task, isSpoken)
    return when {
        asked.state.phase != Phase.READY -> description
        isMixing -> "이제 배운 소리를 모두 섞어 냅니다.\n$goalText"
        else -> "$description\n$goalText"
    }
}

/** 이 단계에서 얼마나 풀고, 무엇을 넘겨야 하는지. */
private val TrainingRunUiState.goalText: String
    get() {
        val goal = run.task.goal
        return when (run.task) {
            is TrainingTask.Lesson ->
                if (isIntroductory) "먼저 새 소리를 가장 비슷한 소리와 견줘 ${TrainingRun.SHORT_RUN_COUNT}문제를 풉니다." else goal.passText

            is TrainingTask.Review -> "${goal.window}문제 중 ${goal.required}개를 맞히면 복습을 마칩니다."
            is TrainingTask.Pair -> "${goal.window}문제 중 ${goal.required}개를 맞히면 오늘 맞힌 것으로 셉니다."
        }
    }
