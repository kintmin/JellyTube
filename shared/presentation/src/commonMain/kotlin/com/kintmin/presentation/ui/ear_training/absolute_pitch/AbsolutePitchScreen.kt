package com.kintmin.presentation.ui.ear_training.absolute_pitch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.LeaveRunGuard
import com.kintmin.presentation.ui.ear_training.common.PianoAnswerView
import com.kintmin.presentation.ui.ear_training.common.QuestionProgressView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AbsolutePitchScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<AbsolutePitchViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(AbsolutePitchIntent.OnStop) }
    AbsolutePitchScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun AbsolutePitchScreen(navigateToBack: () -> Unit, data: AbsolutePitchUiState, sendIntent: (AbsolutePitchIntent) -> Unit) {
    if (data.isFinished) {
        AbsolutePitchResultView(data = data, onClickLeave = navigateToBack, onClickRestart = { sendIntent(AbsolutePitchIntent.OnClickRestart) })
        return
    }
    LeaveRunGuard(
        losesProgress = data.answers.isNotEmpty(),
        title = "그만할까요?",
        message = "지금까지 답한 것은 남지 않습니다.",
        onAsk = { sendIntent(AbsolutePitchIntent.OnStop) },
        onLeave = navigateToBack,
    ) { leave ->
        EarTestScaffold(
            title = ABSOLUTE_PITCH_NAME,
            overline = "재미로 해 보기",
            data = data,
            statusTitle = if (data.isStarted) "무슨 음일까요?" else "음만 듣고 이름을 맞혀 보세요",
            statusDescription = if (data.isStarted) {
                "맞았는지는 끝나고 알려 줍니다."
            } else {
                "도를 먼저 들려주지 않고 음 ${data.questions.size}개가 하나씩 나옵니다.\n높은 도와 낮은 도는 가리지 않습니다."
            },
            onClickBack = leave,
            onClickProceed = { sendIntent(AbsolutePitchIntent.OnClickProceed) },
            onClickPart = { sendIntent(AbsolutePitchIntent.OnClickListen) },
            choices = { modifier ->
                PianoAnswerView(
                    modifier = modifier,
                    keyStateOf = data::keyStateOf,
                    enabled = data.isStarted,
                    onClickKey = { sendIntent(AbsolutePitchIntent.OnClickKey(it)) },
                    tonality = Tonality.MAJOR,
                )
            },
            proceedText = when {
                !data.isStarted -> "첫 음 듣기"
                data.answers.size == data.questions.lastIndex -> "결과 보기"
                else -> "다음"
            },
            belowTopBar = {
                QuestionProgressView(
                    answeredCount = data.answers.size,
                    number = data.answers.size + 1,
                    count = data.questions.size,
                    hitCount = null,
                )
            },
        )
    }
}

@Preview
@Composable
private fun AbsolutePitchScreenPreview() {
    JellyTubeTheme {
        AbsolutePitchScreen(navigateToBack = {}, data = AbsolutePitchUiState(isStarted = true, chosenKey = 4), sendIntent = {})
    }
}
