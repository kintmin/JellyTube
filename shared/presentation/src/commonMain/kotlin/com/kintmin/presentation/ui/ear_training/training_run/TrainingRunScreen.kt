package com.kintmin.presentation.ui.ear_training.training_run

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.ui.ear_training.training_run.view.TrainingQuestionView
import com.kintmin.presentation.ui.ear_training.training_run.view.TrainingResultView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TrainingRunScreen(navigateToBack: () -> Unit, navigateToNextTask: (TrainingTask) -> Unit) {
    val viewModel = koinViewModel<TrainingRunViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(TrainingRunIntent.OnStop) }
    TrainingRunScreen(
        navigateToBack = navigateToBack,
        navigateToNextTask = navigateToNextTask,
        data = data,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun TrainingRunScreen(
    navigateToBack: () -> Unit,
    navigateToNextTask: (TrainingTask) -> Unit,
    data: TrainingRunUiState,
    sendIntent: (TrainingRunIntent) -> Unit,
) {
    val training = data.training
    if (training != null) {
        TrainingResultView(
            data = data,
            training = training,
            onClickLeave = navigateToBack,
            onClickNext = navigateToNextTask,
            onClickRestart = { sendIntent(TrainingRunIntent.OnClickRestart) },
        )
        return
    }
    var isLeaveDialogVisible by rememberSaveable { mutableStateOf(false) }
    // 나가면 처음부터 다시 풀어야 하므로, 답한 것이 있으면 먼저 묻는다.
    val losesProgress = data.run.results.isNotEmpty() && !data.run.isOver
    val leave = {
        if (losesProgress) {
            sendIntent(TrainingRunIntent.OnStop)
            isLeaveDialogVisible = true
        } else {
            navigateToBack()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = losesProgress,
    ) {
        leave()
    }
    TrainingQuestionView(data = data, onClickBack = leave, sendIntent = sendIntent)
    JellyTubeConfirmDialog(
        showDialog = isLeaveDialogVisible,
        title = "연습을 그만할까요?",
        message = "지금까지 맞힌 것은 기록에 남습니다. 다시 열면 첫 문제부터 풉니다.",
        dismissText = "계속하기",
        confirmText = "그만하기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = navigateToBack,
        onDismiss = { isLeaveDialogVisible = false },
    )
}

@Preview
@Composable
private fun TrainingRunScreenPreview() {
    JellyTubeTheme {
        TrainingRunScreen(
            navigateToBack = {},
            navigateToNextTask = {},
            data = TrainingRunUiState(
                run = TrainingRun(TrainingTask.Review(EarLesson.CHORD_TRIAD), listOf(true, false, true)),
                isDaily = true,
                startedAtMillis = 0,
            ),
            sendIntent = {},
        )
    }
}
