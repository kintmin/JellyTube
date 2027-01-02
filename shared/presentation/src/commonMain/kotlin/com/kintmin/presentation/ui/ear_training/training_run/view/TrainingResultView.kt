package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.CueSound
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.presentation.ui.ear_training.common.EarResultScaffold
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunUiState

@Composable
internal fun TrainingResultView(
    data: TrainingRunUiState,
    training: Training,
    onStartScene: (CueSound) -> Unit,
    onClickLeave: () -> Unit,
    onClickNext: (TrainingTask) -> Unit,
    onClickRestart: () -> Unit,
    onClickMissedSound: (MissedSound) -> Unit,
    onClickNote: () -> Unit,
) {
    EarResultScaffold(
        growth = data.growth,
        timeline = remember(data.previousGrowth, data.run) { data.growthTimeline },
        onStartScene = onStartScene,
        bottomBar = {
            TrainingResultActionBar(
                isDaily = data.isDaily,
                nextTask = data.nextTask,
                onClickLeave = onClickLeave,
                onClickNext = onClickNext,
                onClickRestart = onClickRestart,
            )
        },
        content = { modifier ->
            TrainingResultTextView(
                modifier = modifier,
                data = data,
                training = training,
                onClickMissedSound = onClickMissedSound,
                onClickNote = onClickNote,
            )
        },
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
                doneDailyTaskCount = 1,
            ),
            onStartScene = {},
            onClickLeave = {},
            onClickNext = {},
            onClickRestart = {},
            onClickMissedSound = {},
            onClickNote = {},
        )
    }
}
