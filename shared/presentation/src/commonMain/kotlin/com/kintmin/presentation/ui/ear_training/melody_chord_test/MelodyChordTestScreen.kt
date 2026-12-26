package com.kintmin.presentation.ui.ear_training.melody_chord_test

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
import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.melodyChordAnswers
import com.kintmin.domain.ear_training.rule.nextMelodyChordQuestion
import com.kintmin.presentation.ui.ear_training.CHORD_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.MELODY_CHORD_TEST_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.LevelChipsView
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.common.tonicTitleIn
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

private val ANSWER_MIN_WIDTH = 132.dp

@Composable
fun MelodyChordTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<MelodyChordTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(MelodyChordTestIntent.OnStop) }
    MelodyChordTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun MelodyChordTestScreen(
    navigateToBack: () -> Unit,
    data: MelodyChordTestUiState,
    sendIntent: (MelodyChordTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = MELODY_CHORD_TEST_NAME,
        overline = if (data.phase == Phase.READY) CHORD_LISTENING_NAME else data.level.label,
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(MelodyChordTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(MelodyChordTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            AnswerChoicesView(
                modifier = modifier,
                choices = data.level.melodyChordAnswers,
                textOf = { it.text },
                minChoiceWidth = ANSWER_MIN_WIDTH,
                enabled = data.phase != Phase.READY,
                markOf = data::markOf,
                soundingChoice = data.soundingChord,
                onClickChoice = { sendIntent(MelodyChordTestIntent.OnClickAnswer(it)) },
            )
        },
        aboveChoices = if (data.phase == Phase.READY) {
            { LevelChipsView(selected = data.level, onSelect = { sendIntent(MelodyChordTestIntent.OnSelectLevel(it)) }) }
        } else {
            null
        },
        steps = data.steps,
    )
}

/** 두 화음 가운데 지금 울리는 쪽. 화음 하나로 묻는 문제의 보기는 울리는 화음이 아니다. */
private val MelodyChordTestUiState.soundingChord: MelodyChordAnswer?
    get() {
        val order = when (val step = sounding?.step) {
            is EarTestStep.Chord -> step.order
            is EarTestStep.NoteOverChord -> step.chordOrder
            else -> null
        }
        return if (question.asksRole || order == null) null else level.melodyChordAnswers[order]
    }

private val MelodyChordTestUiState.steps: ListeningSteps
    get() {
        val tonicLabels = if (question.asksRole) listOf(TONIC_CHORDS_LABEL, Tonality.MAJOR.tonicName) else emptyList()
        return ListeningSteps(
            labels = tonicLabels + listOf("화음", "맞힐 음"),
            current = when (questionStep) {
                EarTestStep.TonicChords -> 0
                EarTestStep.Tonic -> 1
                is EarTestStep.Chord -> tonicLabels.size
                is EarTestStep.NoteOverChord -> tonicLabels.size + 1
                else -> null
            },
        )
    }

private val MelodyChordTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "높은 음을 들어 보세요"
        Phase.ANSWERING -> tonicTitleIn(Tonality.MAJOR) ?: when {
            question.asksRole -> "화음의 어떤 음이었나요?"
            else -> "어느 화음에 든 음인가요?"
        }

        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val MelodyChordTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> level.guide
        Phase.ANSWERING -> "보기를 고르고 확인을 누르세요.\n보기의 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED ->
            question.explanation + if (question.asksRole) "\n보기를 누르면 같은 화음 위의 다른 음을 들을 수 있습니다." else ""
    }

private val EarTestLevel.guide: String
    get() = when (this) {
        EarTestLevel.BEGINNER ->
            "높은 멜로디 음 하나를 두 화음 위에서 차례로 듣고, 그 음이 든 화음을 고릅니다.\n" +
                "들어 있지 않은 쪽에서는 멜로디가 화음과 부딪칩니다."

        EarTestLevel.INTERMEDIATE ->
            "높은 멜로디 음 하나를 두 화음 위에서 차례로 듣고, 그 음이 든 화음을 고릅니다.\n" +
                "들어 있지 않은 쪽도 부드럽게 들립니다. 멜로디가 화음에 녹아드는지, 따로 떠 있는지 들어 보세요."

        EarTestLevel.ADVANCED ->
            "도를 들은 뒤, 화음 위의 높은 멜로디 음이 그 화음의 어떤 음인지 고릅니다.\n" +
                "근음은 화음의 가장 낮은 음입니다. 거기서 음계를 따라 세어 세 번째가 3음, 다섯 번째가 5음입니다."
    }

@Preview
@Composable
private fun MelodyChordTestScreenPreview() {
    JellyTubeTheme {
        MelodyChordTestScreen(
            navigateToBack = {},
            data = MelodyChordTestUiState(
                level = EarTestLevel.BEGINNER,
                question = nextMelodyChordQuestion(EarTestLevel.BEGINNER, previous = null),
                phase = Phase.GRADED,
                chosenAnswer = MelodyChordAnswer.FIRST_CHORD,
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
