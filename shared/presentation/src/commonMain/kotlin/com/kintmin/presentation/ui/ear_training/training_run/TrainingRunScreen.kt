package com.kintmin.presentation.ui.ear_training.training_run

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.presentation.ui.ear_training.common.LeaveRunGuard
import com.kintmin.presentation.ui.ear_training.common.NewCreatureGate
import com.kintmin.presentation.ui.ear_training.training_run.view.TrainingQuestionView
import com.kintmin.presentation.ui.ear_training.training_run.view.TrainingResultView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TrainingRunScreen(
    navigateToBack: () -> Unit,
    navigateToNextTask: (TrainingTask) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToShareCreature: (SeaCreatureGrowth) -> Unit,
) {
    val viewModel = koinViewModel<TrainingRunViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(TrainingRunIntent.OnStop) }
    NewCreatureGate(
        previous = data.previousGrowth,
        growth = data.growth,
        isFinished = data.training != null,
        onLeave = navigateToBack,
        onStartScene = { viewModel.sendIntent(TrainingRunIntent.OnStartScene(it)) },
        onSkipScene = { viewModel.sendIntent(TrainingRunIntent.OnSkipScene) },
        onClickShare = navigateToShareCreature,
    ) { leave ->
        TrainingRunScreen(
            navigateToBack = leave,
            navigateToNextTask = navigateToNextTask,
            navigateToWrongAnswerNote = navigateToWrongAnswerNote,
            data = data,
            sendIntent = viewModel::sendIntent,
        )
    }
}

@Composable
fun TrainingRunScreen(
    navigateToBack: () -> Unit,
    navigateToNextTask: (TrainingTask) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    data: TrainingRunUiState,
    sendIntent: (TrainingRunIntent) -> Unit,
) {
    val training = data.training
    if (training != null) {
        TrainingResultView(
            data = data,
            training = training,
            onStartScene = { sendIntent(TrainingRunIntent.OnStartScene(it)) },
            onClickLeave = navigateToBack,
            onClickNext = navigateToNextTask,
            onClickRestart = { sendIntent(TrainingRunIntent.OnClickRestart) },
            onClickMissedSound = { sendIntent(TrainingRunIntent.OnClickMissedSound(it)) },
            onClickNote = navigateToWrongAnswerNote,
        )
        return
    }
    LeaveRunGuard(
        losesProgress = data.run.results.isNotEmpty() && !data.run.isOver,
        title = "연습을 그만할까요?",
        message = "지금까지 맞힌 것은 기록에 남습니다. 다시 열면 첫 문제부터 풉니다.",
        onAsk = { sendIntent(TrainingRunIntent.OnStop) },
        onLeave = navigateToBack,
    ) { leave ->
        TrainingQuestionView(data = data, onClickBack = leave, sendIntent = sendIntent)
    }
}

@Preview
@Composable
private fun TrainingRunScreenPreview() {
    JellyTubeTheme {
        TrainingRunScreen(
            navigateToBack = {},
            navigateToNextTask = {},
            navigateToWrongAnswerNote = {},
            data = TrainingRunUiState(
                run = TrainingRun(TrainingTask.Review(EarLesson.CHORD_TRIAD), listOf(true, false, true)),
                isDaily = true,
                startedAtMillis = 0,
            ),
            sendIntent = {},
        )
    }
}
