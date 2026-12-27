package com.kintmin.presentation.ui.ear_training.pitch_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.presentation.ui.ear_training.amountName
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
import com.kintmin.presentation.ui.ear_training.guideIn
import com.kintmin.presentation.ui.ear_training.senseName
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PitchTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<PitchTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(PitchTestIntent.OnStop) }
    PitchTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun PitchTestScreen(
    navigateToBack: () -> Unit,
    data: PitchTestUiState,
    sendIntent: (PitchTestIntent) -> Unit,
) {
    val tonality = data.question.tonality
    EarTestScaffold(
        title = data.test.amountName,
        overline = data.test.senseName + if (data.test.isRelative && data.phase != Phase.READY) " ${tonality.label}" else "",
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(PitchTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(PitchTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            PianoAnswerView(
                modifier = modifier,
                keyStateOf = data::keyStateOf,
                enabled = data.phase != Phase.READY,
                onClickKey = { sendIntent(PitchTestIntent.OnClickKey(it)) },
                tonality = tonality,
                soundingKey = tonality.tonicKey.takeIf { data.sounding?.step == EarTestStep.Tonic },
            )
        },
        aboveChoices = if (data.test.isRelative && data.phase == Phase.READY) {
            { TonalityChipsView(selected = tonality, onSelect = { sendIntent(PitchTestIntent.OnSelectTonality(it)) }) }
        } else {
            null
        },
        steps = data.steps,
    )
}

internal val PitchTestUiState.steps: ListeningSteps?
    get() = if (test.isRelative) {
        ListeningSteps(
            labels = listOf(TONIC_CHORDS_LABEL, question.tonality.tonicName, if (test.isChord) "맞힐 화음" else "맞힐 음"),
            current = when (questionStep) {
                EarTestStep.TonicChords -> 0
                EarTestStep.Tonic -> 1
                EarTestStep.Asked -> 2
                else -> null
            },
        )
    } else {
        null
    }

internal val PitchTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "잘 들어 보세요"
        Phase.ANSWERING -> tonicTitleIn(question.tonality) ?: when {
            test.isChord -> "어떤 음들이 울렸나요?"
            else -> "어떤 음이었나요?"
        }

        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

internal val PitchTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> test.guideIn(question.tonality)
        Phase.ANSWERING -> {
            val count = if (test.isChord) "음 ${test.noteCount}개 중 ${chosenKeys.size}개를 골랐습니다. 다시 누르면 빠집니다.\n" else ""
            "${count}건반 소리는 답을 확인한 뒤에 납니다."
        }

        Phase.GRADED -> {
            val result = if (isCorrect) {
                "정답: ${namesOf(question.answer)}"
            } else {
                "정답: ${namesOf(question.answer)}\n고른 답: ${namesOf(chosenKeys)}"
            }
            "$result\n건반을 눌러 소리를 견줘 보세요."
        }
    }

private fun PitchTestUiState.namesOf(keys: Set<Int>): String = keys.sorted().joinToString { question.tonality.nameOf(it) }

@Preview
@Composable
private fun PitchTestScreenReadyPreview() {
    JellyTubeTheme {
        PitchTestScreen(
            navigateToBack = {},
            data = PitchTestUiState(PitchQuestion(PitchTest.RELATIVE_NOTE, doMidi = 60, midis = listOf(65))),
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun PitchTestScreenGradedPreview() {
    JellyTubeTheme {
        PitchTestScreen(
            navigateToBack = {},
            data = PitchTestUiState(
                question = PitchQuestion(PitchTest.ABSOLUTE_CHORD, doMidi = 60, midis = listOf(62, 65, 69)),
                phase = Phase.GRADED,
                chosenKeys = setOf(2, 5, 8),
                gradedCount = 4,
                correctCount = 3,
            ),
            sendIntent = {},
        )
    }
}
