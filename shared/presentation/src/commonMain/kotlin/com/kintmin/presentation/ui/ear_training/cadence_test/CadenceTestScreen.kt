package com.kintmin.presentation.ui.ear_training.cadence_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.cadences
import com.kintmin.domain.ear_training.rule.nextCadenceQuestion
import com.kintmin.presentation.ui.ear_training.CADENCE_TEST_NAME
import com.kintmin.presentation.ui.ear_training.CHORD_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.TonalityAndLevelChipsView
import com.kintmin.presentation.ui.ear_training.common.feeling
import com.kintmin.presentation.ui.ear_training.common.label
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.common.tonicTitleIn
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

private val CADENCE_MIN_WIDTH = 132.dp

@Composable
fun CadenceTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<CadenceTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(CadenceTestIntent.OnStop) }
    CadenceTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun CadenceTestScreen(
    navigateToBack: () -> Unit,
    data: CadenceTestUiState,
    sendIntent: (CadenceTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = CADENCE_TEST_NAME,
        overline = if (data.phase == Phase.READY) CHORD_LISTENING_NAME else "${data.question.tonality.label} ${data.level.label}",
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescriptionOf(isSpoken = false),
        spokenStatusDescription = data.statusDescriptionOf(isSpoken = true),
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(CadenceTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(CadenceTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            AnswerChoicesView(
                modifier = modifier,
                choices = data.level.cadences,
                textOf = { ChoiceText(name = it.feeling, detail = it.term) },
                minChoiceWidth = CADENCE_MIN_WIDTH,
                enabled = data.phase != Phase.READY,
                markOf = data::markOf,
                onClickChoice = { sendIntent(CadenceTestIntent.OnClickCadence(it)) },
            )
        },
        aboveChoices = if (data.phase == Phase.READY) {
            {
                TonalityAndLevelChipsView(
                    tonality = data.question.tonality,
                    level = data.level,
                    onSelectTonality = { sendIntent(CadenceTestIntent.OnSelectTonality(it)) },
                    onSelectLevel = { sendIntent(CadenceTestIntent.OnSelectLevel(it)) },
                )
            }
        } else {
            null
        },
        steps = data.steps,
    )
}

private val CadenceTestUiState.steps: ListeningSteps
    get() {
        val chordCount = question.phrases.getValue(question.answer).voicings.size
        return ListeningSteps(
            labels = listOf(TONIC_CHORDS_LABEL, question.tonality.tonicName) + (1 until chordCount).map { "$it" } + "끝",
            current = when (val step = questionStep) {
                EarTestStep.TonicChords -> 0
                EarTestStep.Tonic -> 1
                is EarTestStep.Chord -> 2 + step.order
                else -> null
            },
        )
    }

private val CadenceTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "끝나는 느낌을 들어 보세요"
        Phase.ANSWERING -> tonicTitleIn(question.tonality) ?: "어떻게 끝났나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private fun CadenceTestUiState.statusDescriptionOf(isSpoken: Boolean): String {
    fun explain(cadence: Cadence) =
        "${cadence.term}: ${question.phrases.getValue(cadence).ending.endingText(question.tonality, isSpoken)}\n${cadence.clueIn(question.tonality)}"
    return when (phase) {
        Phase.READY ->
            "${question.tonality.tonicName}를 듣고, 이어지는 화음이 어떻게 끝나는지 맞힙니다. 난이도를 고르면 아래의 보기가 바뀝니다.\n" +
                "마지막 화음이 ${question.tonality.tonicName}로 돌아왔는지, 가장 낮은 음인 베이스가 어디로 가는지 귀를 기울이세요."

        Phase.ANSWERING -> "보기를 고르고 확인을 누르세요.\n보기의 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED ->
            if (isCorrect) {
                "${explain(question.answer)}\n보기를 누르면 같은 앞부분이 다르게 끝나는 것을 들을 수 있습니다."
            } else {
                listOfNotNull("정답 ${explain(question.answer)}", chosenCadence?.let { "고른 답 ${explain(it)}" })
                    .joinToString("\n\n")
            }
    }
}

@Preview
@Composable
private fun CadenceTestScreenPreview() {
    JellyTubeTheme {
        CadenceTestScreen(
            navigateToBack = {},
            data = CadenceTestUiState(
                level = EarTestLevel.ADVANCED,
                question = nextCadenceQuestion(EarTestLevel.ADVANCED, Tonality.MINOR, previous = null).copy(answer = Cadence.DECEPTIVE),
                phase = Phase.GRADED,
                chosenCadence = Cadence.AUTHENTIC,
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
