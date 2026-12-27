package com.kintmin.presentation.ui.ear_training.progression_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.PROGRESSION_LENGTH
import com.kintmin.domain.ear_training.rule.progressionChords
import com.kintmin.presentation.ui.ear_training.CHORD_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.PROGRESSION_TEST_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.AnswerSlotsView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.TonalityAndLevelChipsView
import com.kintmin.presentation.ui.ear_training.common.exampleKeyName
import com.kintmin.presentation.ui.ear_training.common.label
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.common.textIn
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.common.tonicTitleIn
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

internal val CHORD_MIN_WIDTH = 64.dp

@Composable
fun ProgressionTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<ProgressionTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ProgressionTestIntent.OnStop) }
    ProgressionTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun ProgressionTestScreen(
    navigateToBack: () -> Unit,
    data: ProgressionTestUiState,
    sendIntent: (ProgressionTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = PROGRESSION_TEST_NAME,
        overline = if (data.phase == Phase.READY) CHORD_LISTENING_NAME else "${data.question.tonality.label} ${data.level.label}",
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(ProgressionTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(ProgressionTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            AnswerChoicesView(
                modifier = modifier,
                choices = data.question.tonality.progressionChords(data.level),
                textOf = { it.textIn(data.question.tonality) },
                minChoiceWidth = CHORD_MIN_WIDTH,
                enabled = data.phase != Phase.READY,
                onClickChoice = { sendIntent(ProgressionTestIntent.OnClickChord(it)) },
            )
        },
        aboveChoices = {
            if (data.phase == Phase.READY) {
                TonalityAndLevelChipsView(
                    tonality = data.question.tonality,
                    level = data.level,
                    onSelectTonality = { sendIntent(ProgressionTestIntent.OnSelectTonality(it)) },
                    onSelectLevel = { sendIntent(ProgressionTestIntent.OnSelectLevel(it)) },
                )
            } else {
                AnswerSlotsView(
                    slots = data.slots,
                    noun = "화음",
                    nameOf = { it.textIn(data.question.tonality).name },
                    spokenNameOf = { it.textIn(data.question.tonality).spoken },
                    onClickSlot = { sendIntent(ProgressionTestIntent.OnClickSlot(it)) },
                    soundingSlot = (data.sounding?.step as? EarTestStep.Chord)?.order,
                )
            }
        },
        steps = data.steps,
    )
}

internal val ProgressionTestUiState.steps: ListeningSteps
    get() = ListeningSteps(
        labels = listOf(TONIC_CHORDS_LABEL, question.tonality.tonicName, "문제"),
        current = when (questionStep) {
            EarTestStep.TonicChords -> 0
            EarTestStep.Tonic -> 1
            is EarTestStep.Chord -> 2
            else -> null
        },
    )

internal val ProgressionTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "화음의 자리를 들어 보세요"
        Phase.ANSWERING -> tonicTitleIn(question.tonality) ?: "어떤 화음으로 이어졌나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

internal val ProgressionTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY ->
            "${question.tonality.tonicName}를 듣고, 이어지는 화음 ${PROGRESSION_LENGTH}개가 그 조의 몇 번째 화음인지 맞힙니다. " +
                "${question.tonality.tonicName}의 높이는 문제마다 바뀝니다.\n" +
                notation +
                "\n가장 낮은 음을 먼저 듣고, 그다음 밝은지 어두운지를 들으면 가려내기 쉽습니다."

        Phase.ANSWERING -> "들린 차례대로 화음을 누르세요. 채운 칸을 누르면 비워집니다.\n화음 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED -> {
            val result = if (isCorrect) "" else "${PROGRESSION_LENGTH}개 중 ${hitCount}개를 맞혔습니다.\n"
            "${result}풀이는 가장 낮은 음만 먼저, 그다음 화음과 함께 들려줍니다. 화음을 눌러 소리를 견줘 보세요."
        }
    }

private val ProgressionTestUiState.notation: String
    get() {
        val isMinor = question.tonality == Tonality.MINOR
        val numerals = when (level) {
            EarTestLevel.BEGINNER ->
                if (isMinor) "i은 라, iv는 레, V는 미에서 쌓은 화음입니다." else "I은 도, IV는 파, V는 솔에서 쌓은 화음입니다."

            EarTestLevel.INTERMEDIATE -> "숫자는 음계의 몇 번째 음에서 쌓았는지입니다. 큰 글자는 장3화음, 작은 글자는 단3화음입니다."
            EarTestLevel.ADVANCED ->
                if (isMinor) {
                    "i6과 V6은 가운데 음을 맨 아래로 옮긴 화음입니다. iiø7은 시에서 쌓은 반감7화음입니다."
                } else {
                    "I6과 V6은 가운데 음을 맨 아래로 옮긴 화음입니다. V7/V는 V로, V7/vi는 vi로 끌고 가는 화음입니다."
                }
        }
        return "$numerals 아래에 ${question.tonality.exampleKeyName}일 때의 이름을 적었습니다."
    }

@Preview
@Composable
private fun ProgressionTestScreenPreview() {
    JellyTubeTheme {
        ProgressionTestScreen(
            navigateToBack = {},
            data = ProgressionTestUiState.of(EarTestLevel.INTERMEDIATE).copy(
                phase = Phase.ANSWERING,
                chosenChords = listOf(ProgressionChord.ONE, ProgressionChord.FIVE, null, null),
            ),
            sendIntent = {},
        )
    }
}
