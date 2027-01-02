package com.kintmin.presentation.ui.ear_training.custom_practice_run

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.ui.ear_training.common.LeaveRunGuard
import com.kintmin.presentation.ui.ear_training.common.NewCreatureGate
import com.kintmin.presentation.ui.ear_training.custom_practice_run.view.CustomPracticeQuestionView
import com.kintmin.presentation.ui.ear_training.custom_practice_run.view.CustomPracticeResultView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CustomPracticeRunScreen(navigateToBack: () -> Unit, navigateToShareCreature: (SeaCreatureGrowth) -> Unit) {
    val viewModel = koinViewModel<CustomPracticeRunViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(CustomPracticeRunIntent.OnStop) }
    NewCreatureGate(
        previous = data?.previousGrowth,
        growth = data?.growth,
        isFinished = data?.isFinished == true,
        onLeave = navigateToBack,
        onStartScene = { viewModel.sendIntent(CustomPracticeRunIntent.OnStartScene(it)) },
        onSkipScene = { viewModel.sendIntent(CustomPracticeRunIntent.OnSkipScene) },
        onClickShare = navigateToShareCreature,
    ) { leave ->
        CustomPracticeRunScreen(navigateToBack = leave, data = data, sendIntent = viewModel::sendIntent)
    }
}

@Composable
fun CustomPracticeRunScreen(
    navigateToBack: () -> Unit,
    data: CustomPracticeRunUiState?,
    sendIntent: (CustomPracticeRunIntent) -> Unit,
) {
    if (data == null) {
        Scaffold(topBar = { DetailTopAppBar(title = "", onClickBack = navigateToBack) }) {}
        return
    }
    if (data.isFinished) {
        CustomPracticeResultView(
            data = data,
            onStartScene = { sendIntent(CustomPracticeRunIntent.OnStartScene(it)) },
            onClickLeave = navigateToBack,
            onClickRestart = { sendIntent(CustomPracticeRunIntent.OnClickRestart) },
        )
        return
    }
    LeaveRunGuard(
        losesProgress = data.answers.isNotEmpty() && !data.isOver,
        title = "연습을 그만할까요?",
        message = "지금까지 맞힌 것은 기록에 남습니다. 다시 열면 첫 문제부터 풉니다.",
        onAsk = { sendIntent(CustomPracticeRunIntent.OnStop) },
        onLeave = navigateToBack,
    ) { leave ->
        CustomPracticeQuestionView(data = data, onClickBack = leave, sendIntent = sendIntent)
    }
}

@Preview
@Composable
private fun CustomPracticeRunScreenPreview() {
    JellyTubeTheme {
        CustomPracticeRunScreen(
            navigateToBack = {},
            data = CustomPracticeRunUiState(
                practice = CustomPractice(
                    createdAtMillis = 0,
                    name = "연습 1",
                    questions = SoundKind.CHORD_KIND.questions,
                    listenLimit = 1,
                    questionCount = 20,
                ),
                startedAtMillis = 0,
                previousGrowth = SeaCreatureGrowth(73),
            ),
            sendIntent = {},
        )
    }
}
