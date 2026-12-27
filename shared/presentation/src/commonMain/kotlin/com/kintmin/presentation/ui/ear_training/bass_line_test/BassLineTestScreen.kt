package com.kintmin.presentation.ui.ear_training.bass_line_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.BASS_LINE_LENGTH
import com.kintmin.presentation.ui.ear_training.BASS_LINE_TEST_NAME
import com.kintmin.presentation.ui.ear_training.CHORD_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerSlotsView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.PianoAnswerView
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.TonalityChipsView
import com.kintmin.presentation.ui.ear_training.common.label
import com.kintmin.presentation.ui.ear_training.common.nameOf
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.common.tonicTitleIn
import com.kintmin.presentation.ui.ear_training.keyboardGuide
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
    val tonality = data.question.tonality
    EarTestScaffold(
        title = BASS_LINE_TEST_NAME,
        overline = if (data.phase == Phase.READY) CHORD_LISTENING_NAME else tonality.label,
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
                tonality = tonality,
                soundingKey = tonality.tonicKey.takeIf { data.sounding?.step == EarTestStep.Tonic },
            )
        },
        aboveChoices = {
            if (data.phase == Phase.READY) {
                TonalityChipsView(selected = tonality, onSelect = { sendIntent(BassLineTestIntent.OnSelectTonality(it)) })
            } else {
                AnswerSlotsView(
                    slots = data.slots,
                    noun = "음",
                    nameOf = tonality::nameOf,
                    onClickSlot = { sendIntent(BassLineTestIntent.OnClickSlot(it)) },
                    soundingSlot = (data.sounding?.step as? EarTestStep.Chord)?.order,
                )
            }
        },
        steps = data.steps,
    )
}

internal val BassLineTestUiState.steps: ListeningSteps
    get() = ListeningSteps(
        labels = listOf(TONIC_CHORDS_LABEL, question.tonality.tonicName, "문제"),
        current = when (questionStep) {
            EarTestStep.TonicChords -> 0
            EarTestStep.Tonic -> 1
            is EarTestStep.Chord -> 2
            else -> null
        },
    )

internal val BassLineTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "낮은 음을 따라가세요"
        Phase.ANSWERING -> tonicTitleIn(question.tonality) ?: "가장 낮은 음은 어떻게 움직였나요?"

        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

internal val BassLineTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY ->
            "${question.tonality.tonicName}를 듣고, 이어지는 화음 ${BASS_LINE_LENGTH}개에서 가장 낮은 음만 차례대로 맞힙니다.\n" +
                "낮은 음을 편한 높이로 흥얼거리면 따라가기 쉽습니다.\n" +
                question.tonality.keyboardGuide

        Phase.ANSWERING -> "들린 차례대로 건반을 누르세요. 채운 칸을 누르면 비워집니다.\n건반 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED -> {
            val result = if (isCorrect) "" else "${BASS_LINE_LENGTH}개 중 ${hitCount}개를 맞혔습니다.\n"
            "${result}풀이는 낮은 음만 먼저, 그다음 화음과 함께 들려줍니다. 건반을 눌러 소리를 견줘 보세요."
        }
    }

@Preview
@Composable
private fun BassLineTestScreenPreview() {
    JellyTubeTheme {
        BassLineTestScreen(
            navigateToBack = {},
            data = BassLineTestUiState(
                question = BassLineQuestion(
                    tonality = Tonality.MAJOR,
                    tonicMidi = 60,
                    chords = listOf(listOf(48, 64, 67, 72), listOf(55, 62, 67, 71), listOf(57, 64, 69, 72), listOf(53, 65, 69, 72)),
                ),
                phase = Phase.ANSWERING,
                chosenKeys = listOf(0, 7, null, null),
            ),
            sendIntent = {},
        )
    }
}
