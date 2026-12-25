package com.kintmin.presentation.ui.ear_training.chord_kind_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.ChordKindQuestion
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.rule.chordKinds
import com.kintmin.musictheory.ChordKind
import com.kintmin.presentation.extension.text
import com.kintmin.presentation.ui.ear_training.CHORD_KIND_TEST_NAME
import com.kintmin.presentation.ui.ear_training.CHORD_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.LevelChipsView
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

private val KIND_MIN_WIDTH = 132.dp

@Composable
fun ChordKindTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<ChordKindTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(ChordKindTestIntent.OnStop) }
    ChordKindTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun ChordKindTestScreen(
    navigateToBack: () -> Unit,
    data: ChordKindTestUiState,
    sendIntent: (ChordKindTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = CHORD_KIND_TEST_NAME,
        overline = if (data.phase == Phase.READY) CHORD_LISTENING_NAME else data.level.label,
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(ChordKindTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(ChordKindTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            AnswerChoicesView(
                modifier = modifier,
                choices = data.level.chordKinds,
                textOf = { ChoiceText(name = it.text.term, detail = it.text.name) },
                minChoiceWidth = KIND_MIN_WIDTH,
                enabled = data.phase != Phase.READY,
                markOf = data::markOf,
                onClickChoice = { sendIntent(ChordKindTestIntent.OnClickKind(it)) },
            )
        },
        aboveChoices = if (data.phase == Phase.READY) {
            { LevelChipsView(selected = data.level, onSelect = { sendIntent(ChordKindTestIntent.OnSelectLevel(it)) }) }
        } else {
            null
        },
    )
}

private val ChordKindTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "화음의 색깔을 들어 보세요"
        Phase.ANSWERING -> "어떤 화음이었나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val ChordKindTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY ->
            "화음 하나를 듣고 종류를 맞힙니다. 난이도를 고르면 아래의 보기가 바뀝니다.\n" +
                "시작하는 음은 문제마다 바뀝니다. 음의 높이보다 전체의 느낌에 귀를 기울이세요."

        Phase.ANSWERING -> "보기를 고르고 확인을 누르세요.\n보기의 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED ->
            if (isCorrect) {
                "정답: ${question.answer.text.term}\n풀이는 화음을 한 음씩 펼쳐 들려줍니다. 보기를 눌러 다른 화음과 견줘 보세요."
            } else {
                "정답: ${question.answer.text.term}\n고른 답: ${chosenKind?.text?.term}\n" +
                    "풀이는 정답을 한 음씩 펼친 뒤, 고른 답과 정답을 같은 음에서 이어 들려줍니다. 보기를 눌러 견줘 보세요."
            }
    }

@Preview
@Composable
private fun ChordKindTestScreenPreview() {
    JellyTubeTheme {
        ChordKindTestScreen(
            navigateToBack = {},
            data = ChordKindTestUiState(
                level = EarTestLevel.INTERMEDIATE,
                question = ChordKindQuestion(rootMidi = 60, answer = ChordKind.DIMINISHED),
                phase = Phase.GRADED,
                chosenKind = ChordKind.AUGMENTED,
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
