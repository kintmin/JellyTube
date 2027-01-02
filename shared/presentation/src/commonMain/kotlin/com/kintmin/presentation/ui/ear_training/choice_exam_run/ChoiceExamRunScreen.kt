package com.kintmin.presentation.ui.ear_training.choice_exam_run

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.ui.ear_training.choice_exam_run.view.ChoiceExamQuestionView
import com.kintmin.presentation.ui.ear_training.choice_exam_run.view.ChoiceExamResultView
import com.kintmin.presentation.ui.ear_training.common.LeaveRunGuard
import com.kintmin.presentation.ui.ear_training.common.NewCreatureGate
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ChoiceExamRunScreen(navigateToBack: () -> Unit, navigateToShareCreature: (SeaCreatureGrowth) -> Unit) {
    val viewModel = koinViewModel<ChoiceExamRunViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ChoiceExamRunIntent.OnStop) }
    NewCreatureGate(
        previous = data.previousGrowth,
        growth = data.growth,
        isFinished = data.isFinished,
        onLeave = navigateToBack,
        onStartScene = { viewModel.sendIntent(ChoiceExamRunIntent.OnStartScene(it)) },
        onSkipScene = { viewModel.sendIntent(ChoiceExamRunIntent.OnSkipScene) },
        onClickShare = navigateToShareCreature,
    ) { leave ->
        ChoiceExamRunScreen(navigateToBack = leave, data = data, sendIntent = viewModel::sendIntent)
    }
}

@Composable
fun ChoiceExamRunScreen(
    navigateToBack: () -> Unit,
    data: ChoiceExamRunUiState,
    sendIntent: (ChoiceExamRunIntent) -> Unit,
) {
    if (data.isFinished) {
        ChoiceExamResultView(data = data, onClickLeave = navigateToBack, sendIntent = sendIntent)
        return
    }
    LeaveRunGuard(
        losesProgress = data.answeredCount > 0,
        title = "시험을 그만할까요?",
        message = "지금까지 맞힌 것은 기록에 남지만 점수는 매기지 않습니다. 다시 열면 첫 문제부터 풉니다.",
        onAsk = { sendIntent(ChoiceExamRunIntent.OnStop) },
        onLeave = navigateToBack,
    ) { leave ->
        ChoiceExamQuestionView(data = data, onClickBack = leave, sendIntent = sendIntent)
    }
}

@Preview
@Composable
private fun ChoiceExamRunScreenPreview() {
    JellyTubeTheme {
        ChoiceExamRunScreen(
            navigateToBack = {},
            data = ChoiceExamRunUiState(stage = 1, questions = examQuestionsOf(stage = 1, seed = 1), startedAtMillis = 0),
            sendIntent = {},
        )
    }
}
