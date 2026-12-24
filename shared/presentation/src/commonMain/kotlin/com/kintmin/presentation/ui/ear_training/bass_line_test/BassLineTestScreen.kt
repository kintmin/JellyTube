package com.kintmin.presentation.ui.ear_training.bass_line_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.rule.BASS_LINE_LENGTH
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.extension.label
import com.kintmin.presentation.ui.ear_training.BASS_LINE_TEST_NAME
import com.kintmin.presentation.ui.ear_training.CHORD_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerSlotsView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.PianoAnswerView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BassLineTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<BassLineTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(BassLineTestIntent.OnStop) }
    BassLineTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun BassLineTestScreen(
    navigateToBack: () -> Unit,
    data: BassLineTestUiState,
    sendIntent: (BassLineTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = BASS_LINE_TEST_NAME,
        overline = CHORD_LISTENING_NAME,
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(BassLineTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(BassLineTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            PianoAnswerView(
                modifier = modifier,
                keyStateOf = data::keyStateOf,
                enabled = data.phase != Phase.READY,
                onClickKey = { sendIntent(BassLineTestIntent.OnClickKey(it)) },
            )
        },
        aboveChoices = if (data.phase == Phase.READY) {
            null
        } else {
            {
                AnswerSlotsView(
                    slots = data.slots,
                    noun = "음",
                    nameOf = { it.keyName },
                    onClickSlot = { sendIntent(BassLineTestIntent.OnClickSlot(it)) },
                )
            }
        },
    )
}

private val BassLineTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "낮은 음을 따라가세요"
        Phase.ANSWERING ->
            if (sounding?.isLeadIn == true) "도를 기억하세요" else "가장 낮은 음은 어떻게 움직였나요?"

        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val BassLineTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY ->
            "도를 듣고, 이어지는 화음 ${BASS_LINE_LENGTH}개에서 가장 낮은 음만 차례대로 맞힙니다.\n" +
                "낮은 음을 편한 높이로 흥얼거리면 따라가기 쉽습니다.\n" +
                "도의 높이는 문제마다 바뀝니다. 건반의 도를 방금 들은 도로 생각하고 고르세요."

        Phase.ANSWERING -> "들린 차례대로 건반을 누르세요. 채운 칸을 누르면 비워집니다.\n건반 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED -> {
            val result = if (isCorrect) "" else "${BASS_LINE_LENGTH}개 중 ${hitCount}개를 맞혔습니다.\n"
            "${result}풀이는 낮은 음만 먼저, 그다음 화음과 함께 들려줍니다. 건반을 눌러 소리를 견줘 보세요."
        }
    }

private val Int.keyName: String get() = PitchName.COMMON[this].label

@Preview
@Composable
private fun BassLineTestScreenPreview() {
    JellyTubeTheme {
        BassLineTestScreen(
            navigateToBack = {},
            data = BassLineTestUiState(
                question = BassLineQuestion(
                    doMidi = 60,
                    chords = listOf(listOf(48, 64, 67, 72), listOf(55, 62, 67, 71), listOf(57, 64, 69, 72), listOf(53, 65, 69, 72)),
                ),
                phase = Phase.ANSWERING,
                chosenKeys = listOf(0, 7, null, null),
            ),
            sendIntent = {},
        )
    }
}
