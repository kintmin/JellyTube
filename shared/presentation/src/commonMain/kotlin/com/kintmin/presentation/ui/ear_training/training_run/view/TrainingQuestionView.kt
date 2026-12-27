package com.kintmin.presentation.ui.ear_training.training_run.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.goal
import com.kintmin.presentation.ui.ear_training.common.BeatNumberText
import com.kintmin.presentation.ui.ear_training.common.BeatPulseView
import com.kintmin.presentation.ui.ear_training.common.CHOICES_MAX_HEIGHT_RATIO
import com.kintmin.presentation.ui.ear_training.common.CountdownView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.GRID_MAX_HEIGHT_RATIO
import com.kintmin.presentation.ui.ear_training.training.title
import com.kintmin.presentation.ui.ear_training.training_run.AskedQuestion
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunUiState
import com.kintmin.presentation.ui.ear_training.training_run.statusDescriptionOf
import com.kintmin.presentation.ui.ear_training.training_run.statusTitle
import com.kintmin.presentation.ui.ear_training.training_run.stepName
import com.kintmin.presentation.ui.ear_training.training_run.steps

/** 한 문제를 듣고 답하는 화면. */
@Composable
internal fun TrainingQuestionView(
    data: TrainingRunUiState,
    onClickBack: () -> Unit,
    sendIntent: (TrainingRunIntent) -> Unit,
) {
    val asked = data.asked
    val isGridShown = asked is AskedQuestion.Dictation && asked.state.phase != Phase.READY
    Box {
        EarTestScaffold(
            title = data.run.task.title,
            overline = data.stepName,
            data = asked.state,
            statusTitle = data.statusTitle,
            statusDescription = data.statusDescriptionOf(isSpoken = false),
            spokenStatusDescription = data.statusDescriptionOf(isSpoken = true),
            onClickBack = onClickBack,
            onClickProceed = { sendIntent(TrainingRunIntent.OnClickProceed) },
            onClickPart = { sendIntent(TrainingRunIntent.OnClickListen(it)) },
            choices = { modifier -> TrainingAnswerView(modifier = modifier, asked = asked, onAnswer = sendIntent) },
            aboveChoices = { TrainingAnswerSummaryView(asked = asked, onAnswer = sendIntent) },
            steps = asked.steps,
            choicesMaxHeightRatio = if (isGridShown) GRID_MAX_HEIGHT_RATIO else CHOICES_MAX_HEIGHT_RATIO,
            proceedText = "결과 보기".takeIf { data.run.isOver },
            belowTopBar = {
                RecentResultsView(
                    modifier = Modifier.padding(horizontal = screenHorizontalMargin).padding(top = 12.dp, bottom = 4.dp),
                    results = data.stepResults,
                    count = if (data.isIntroductory) TrainingRun.SHORT_RUN_COUNT else data.run.task.goal.window,
                    required = data.run.task.goal.required.takeIf { !data.isIntroductory },
                )
            },
        )
        CountdownView(modifier = Modifier.align(Alignment.Center), countdown = asked.state.sounding?.countdown)
        BeatPulseView(
            // 읽어 주면 들을 소리와 겹친다.
            modifier = Modifier.align(Alignment.Center).clearAndSetSemantics {},
            beat = asked.state.sounding?.countedBeat,
        ) { BeatNumberText(text = "${it.number}", isEmphasized = it.isStrong) }
    }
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
