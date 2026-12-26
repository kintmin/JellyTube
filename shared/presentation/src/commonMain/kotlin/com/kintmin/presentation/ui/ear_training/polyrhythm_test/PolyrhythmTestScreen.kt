package com.kintmin.presentation.ui.ear_training.polyrhythm_test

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
import com.kintmin.domain.ear_training.model.Polyrhythm
import com.kintmin.domain.ear_training.rule.POLYRHYTHM_CYCLES
import com.kintmin.domain.ear_training.rule.nextPolyrhythmQuestion
import com.kintmin.domain.ear_training.rule.polyrhythms
import com.kintmin.presentation.ui.ear_training.POLYRHYTHM_TEST_NAME
import com.kintmin.presentation.ui.ear_training.RHYTHM_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.LevelChipsView
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

private val POLYRHYTHM_MIN_WIDTH = 96.dp

@Composable
fun PolyrhythmTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<PolyrhythmTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(PolyrhythmTestIntent.OnStop) }
    PolyrhythmTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun PolyrhythmTestScreen(
    navigateToBack: () -> Unit,
    data: PolyrhythmTestUiState,
    sendIntent: (PolyrhythmTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = POLYRHYTHM_TEST_NAME,
        overline = if (data.phase == Phase.READY) RHYTHM_LISTENING_NAME else data.level.label,
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(PolyrhythmTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(PolyrhythmTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            AnswerChoicesView(
                modifier = modifier,
                choices = data.level.polyrhythms,
                textOf = { ChoiceText(name = it.label, detail = it.ratioText) },
                minChoiceWidth = POLYRHYTHM_MIN_WIDTH,
                enabled = data.phase != Phase.READY,
                markOf = data::markOf,
                onClickChoice = { sendIntent(PolyrhythmTestIntent.OnClickPolyrhythm(it)) },
            )
        },
        aboveChoices = when (data.phase) {
            Phase.READY -> {
                { LevelChipsView(selected = data.level, onSelect = { sendIntent(PolyrhythmTestIntent.OnSelectLevel(it)) }) }
            }

            Phase.ANSWERING -> null
            Phase.GRADED -> {
                {
                    PolyrhythmLanesView(
                        polyrhythm = data.shownPolyrhythm,
                        upperOrder = data.pulse?.upperOrder,
                        lowerOrder = data.pulse?.lowerOrder,
                    )
                }
            }
        },
        steps = data.steps,
    )
}

private val PolyrhythmTestUiState.steps: ListeningSteps?
    get() = when {
        phase == Phase.GRADED -> ListeningSteps(solutionLabels, current = pulse?.section)
        // 바퀴가 어디서 시작하는지는 두 리듬이 만나는 자리를 찾아 주는 것이라 초급에만 둔다.
        level == EarTestLevel.BEGINNER ->
            ListeningSteps((1..POLYRHYTHM_CYCLES).map { "$it" }, current = (sounding?.step as? EarTestStep.Cycle)?.order)

        else -> null
    }

private val PolyrhythmTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "겹친 두 리듬을 들어 보세요"
        Phase.ANSWERING -> "두 소리는 몇 대 몇인가요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val PolyrhythmTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> {
            val clue = when (level) {
                EarTestLevel.BEGINNER -> "둘이 만나는 첫소리는 높고 세게 울립니다. 거기서 다음에 만날 때까지 한쪽씩 세어 보세요."
                EarTestLevel.INTERMEDIATE -> "둘이 만나는 첫소리만 세게 울립니다. 거기서 다음에 만날 때까지 한쪽씩 세어 보세요."
                EarTestLevel.ADVANCED -> "만나는 자리를 알려 주지 않습니다. 둘이 함께 울리는 때를 먼저 찾으세요."
            }
            "높은 소리와 낮은 소리가 같은 시간을 저마다 고르게 나눕니다. 셋 대 둘은 높은 소리가 세 번 울리는 동안 " +
                "낮은 소리가 두 번 울리는 것입니다.\n$clue"
        }

        Phase.ANSWERING -> "보기는 높은 소리, 낮은 소리의 차례입니다. 고르고 확인을 누르세요.\n보기의 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED -> {
            val chosenLine = if (isCorrect) "" else "고른 답: ${chosen?.label}\n"
            "정답: ${question.answer.label}\n${chosenLine}들리는 차례: ${question.answer.weaveText}\n보기를 눌러 소리를 견줘 보세요."
        }
    }

@Preview
@Composable
private fun PolyrhythmTestScreenPreview() {
    JellyTubeTheme {
        PolyrhythmTestScreen(
            navigateToBack = {},
            data = PolyrhythmTestUiState(
                level = EarTestLevel.INTERMEDIATE,
                question = nextPolyrhythmQuestion(EarTestLevel.INTERMEDIATE, previous = null).copy(answer = Polyrhythm.FOUR_THREE),
                phase = Phase.GRADED,
                chosen = Polyrhythm.THREE_TWO,
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
