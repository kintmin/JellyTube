package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.presentation.ui.ear_training.common.EarResultScaffold
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunUiState

/** 다 풀고 난 뒤. 기준을 넘었는지, 바다 생물이 얼마나 자랐는지, 무엇을 헷갈렸는지 보여 준다. */
@Composable
internal fun TrainingResultView(
    data: TrainingRunUiState,
    training: Training,
    onClickLeave: () -> Unit,
    onClickNext: (TrainingTask) -> Unit,
    onClickRestart: () -> Unit,
) {
    EarResultScaffold(
        growth = data.growth,
        bottomBar = {
            TrainingResultActionBar(
                isDaily = data.isDaily,
                nextTask = data.nextTask,
                onClickLeave = onClickLeave,
                onClickNext = onClickNext,
                onClickRestart = onClickRestart,
            )
        },
        content = { modifier -> TrainingResultTextView(modifier = modifier, data = data, training = training) },
    )
}

@Preview
@Composable
private fun TrainingResultViewPreview() {
    val lesson = EarLesson.INTERVAL_FIFTH
    JellyTubeTheme {
        TrainingResultView(
            data = TrainingRunUiState(
                run = TrainingRun(TrainingTask.Lesson(lesson), List(TrainingRun.SHORT_RUN_COUNT + 9) { it != 7 }),
                isDaily = false,
                startedAtMillis = 0,
                previousGrowth = SeaCreatureGrowth(140),
            ),
            training = Training(
                progresses = mapOf(lesson to LessonProgress(passedAtMillis = 1, reviewCount = 0, daysUntilReview = 1)),
                confusedPairs = emptyList(),
                dailyTasks = emptyList(),
            ),
            onClickLeave = {},
            onClickNext = {},
            onClickRestart = {},
        )
    }
}
