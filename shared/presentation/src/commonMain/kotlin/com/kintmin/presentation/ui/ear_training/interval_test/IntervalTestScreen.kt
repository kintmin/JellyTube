package com.kintmin.presentation.ui.ear_training.interval_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.IntervalQuestion
import com.kintmin.domain.ear_training.model.IntervalQuestion.Playing
import com.kintmin.domain.ear_training.rule.intervals
import com.kintmin.presentation.ui.ear_training.INTERVAL_TEST_NAME
import com.kintmin.presentation.ui.ear_training.RELATIVE_PITCH_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.LevelChipsView
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

private val INTERVAL_MIN_WIDTH = 88.dp

@Composable
fun IntervalTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<IntervalTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(IntervalTestIntent.OnStop) }
    IntervalTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun IntervalTestScreen(
    navigateToBack: () -> Unit,
    data: IntervalTestUiState,
    sendIntent: (IntervalTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = INTERVAL_TEST_NAME,
        overline = if (data.phase == Phase.READY) RELATIVE_PITCH_NAME else data.level.label,
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(IntervalTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(IntervalTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            AnswerChoicesView(
                modifier = modifier,
                choices = data.level.intervals,
                textOf = { ChoiceText(name = it.label, detail = it.sizeText) },
                minChoiceWidth = INTERVAL_MIN_WIDTH,
                enabled = data.phase != Phase.READY,
                markOf = data::markOf,
                onClickChoice = { sendIntent(IntervalTestIntent.OnClickInterval(it)) },
            )
        },
        aboveChoices = if (data.phase == Phase.READY) {
            { LevelChipsView(selected = data.level, onSelect = { sendIntent(IntervalTestIntent.OnSelectLevel(it)) }) }
        } else {
            null
        },
        steps = data.steps,
    )
}

/** 올라가는지 내려가는지는 묻지 않지만, 두 음이 어느 쪽부터 울릴지 모르는 문제에서는 차례로만 부른다. */
private val IntervalTestUiState.steps: ListeningSteps?
    get() {
        val labels = when (question.playing) {
            Playing.UP_AND_DOWN -> listOf("낮은 음", "높은 음", "낮은 음")
            Playing.UP_THEN_TOGETHER, Playing.DOWN_THEN_TOGETHER -> listOf("첫 음", "둘째 음", "함께")
            Playing.TOGETHER -> return null
        }
        return ListeningSteps(labels, current = (questionStep as? EarTestStep.Note)?.order)
    }

private val IntervalTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "두 음의 높이 차이를 들어 보세요"
        Phase.ANSWERING -> "두 음의 높이는 얼마나 다른가요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val IntervalTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> "${level.playingText}\n낮은 음의 높이는 문제마다 바뀝니다."
        Phase.ANSWERING -> "보기를 고르고 확인을 누르세요.\n보기의 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED -> {
            val answer = question.answer
            val chosenLine = if (isCorrect) "" else "고른 답: ${chosen?.label}, ${chosen?.sizeText}\n"
            val solution = if (isCorrect) "다시 들려줍니다." else "다시 들려준 뒤, 고른 답과 정답을 이어 들려줍니다."
            "정답: ${answer.label}, ${answer.sizeText}\n$chosenLine" +
                "장조에서는 ${answer.placeText}\n풀이는 으뜸화음 위에서 $solution"
        }
    }

private val EarTestLevel.playingText: String
    get() = when (this) {
        EarTestLevel.BEGINNER -> "두 음이 올라갔다가 내려옵니다."
        EarTestLevel.INTERMEDIATE -> "두 음이 차례로 울린 뒤 함께 울립니다. 올라가기도 하고 내려가기도 합니다."
        EarTestLevel.ADVANCED -> "두 음이 함께만 울립니다."
    }

@Preview
@Composable
private fun IntervalTestScreenPreview() {
    JellyTubeTheme {
        IntervalTestScreen(
            navigateToBack = {},
            data = IntervalTestUiState(
                level = EarTestLevel.ADVANCED,
                question = IntervalQuestion(
                    lowMidi = 60,
                    answer = EarInterval.MAJOR_THIRD,
                    playing = IntervalQuestion.Playing.TOGETHER,
                ),
                phase = Phase.GRADED,
                chosen = EarInterval.PERFECT_FOURTH,
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
