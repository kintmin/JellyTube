package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.goal
import com.kintmin.presentation.ui.ear_training.common.RecentResultsView
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestionScaffold
import com.kintmin.presentation.ui.ear_training.training.title
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunUiState
import com.kintmin.presentation.ui.ear_training.training_run.statusDescriptionOf
import com.kintmin.presentation.ui.ear_training.training_run.stepName

@Composable
internal fun TrainingQuestionView(
    data: TrainingRunUiState,
    onClickBack: () -> Unit,
    sendIntent: (TrainingRunIntent) -> Unit,
) {
    AskedQuestionScaffold(
        asked = data.asked,
        title = data.run.task.title,
        overline = data.stepName,
        statusDescriptionOf = data::statusDescriptionOf,
        onClickBack = onClickBack,
        onClickProceed = { sendIntent(TrainingRunIntent.OnClickProceed) },
        onClickPart = { sendIntent(TrainingRunIntent.OnClickListen(it)) },
        onAnswer = { sendIntent(TrainingRunIntent.OnAnswer(it)) },
        belowTopBar = {
            RecentResultsView(
                modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(top = 12.dp, bottom = 4.dp),
                results = data.stepResults,
                count = if (data.isIntroductory) TrainingRun.SHORT_RUN_COUNT else data.run.task.goal.window,
                required = data.run.task.goal.required.takeIf { !data.isIntroductory },
            )
        },
        proceedText = "결과 보기".takeIf { data.run.isOver },
    )
}

@Preview
@Composable
private fun TrainingQuestionViewPreview() {
    JellyTubeTheme {
        TrainingQuestionView(
            data = TrainingRunUiState(TrainingRun(TrainingTask.Lesson(EarLesson.INTERVAL_FIFTH)), isDaily = true, startedAtMillis = 0),
            onClickBack = {},
            sendIntent = {},
        )
    }
}
