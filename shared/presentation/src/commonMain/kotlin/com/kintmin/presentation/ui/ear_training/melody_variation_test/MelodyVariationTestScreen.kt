package com.kintmin.presentation.ui.ear_training.melody_variation_test

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.rule.maxVariationCount
import com.kintmin.domain.ear_training.rule.melodyVariations
import com.kintmin.domain.ear_training.rule.nextMelodyVariationQuestion
import com.kintmin.presentation.ui.ear_training.MELODY_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.MELODY_VARIATION_TEST_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.LevelChipsView
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

private val ANSWER_MIN_WIDTH = 100.dp

@Composable
fun MelodyVariationTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<MelodyVariationTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(MelodyVariationTestIntent.OnStop) }
    MelodyVariationTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun MelodyVariationTestScreen(
    navigateToBack: () -> Unit,
    data: MelodyVariationTestUiState,
    sendIntent: (MelodyVariationTestIntent) -> Unit,
) {
    EarTestScaffold(
        title = MELODY_VARIATION_TEST_NAME,
        overline = if (data.phase == Phase.READY) MELODY_LISTENING_NAME else data.level.label,
        data = data,
        statusTitle = data.statusTitle,
        statusDescription = data.statusDescription,
        onClickBack = navigateToBack,
        onClickProceed = { sendIntent(MelodyVariationTestIntent.OnClickProceed) },
        onClickPart = { sendIntent(MelodyVariationTestIntent.OnClickListen(it)) },
        choices = { modifier ->
            AnswerChoicesView(
                modifier = modifier,
                choices = data.level.melodyVariations,
                textOf = { it.text },
                minChoiceWidth = ANSWER_MIN_WIDTH,
                enabled = data.phase != Phase.READY,
                markOf = data::markOf,
                onClickChoice = { sendIntent(MelodyVariationTestIntent.OnClickAnswer(it)) },
            )
        },
        aboveChoices = {
            if (data.phase == Phase.READY) {
                LevelChipsView(selected = data.level, onSelect = { sendIntent(MelodyVariationTestIntent.OnSelectLevel(it)) })
            }
            data.comparedMotif?.let { MotifComparisonView(original = data.question.motif, compared = it) }
        },
        steps = data.steps,
    )
}

/** 그대로인 문제도 있어, 채점하기 전에는 두 번째를 바뀐 멜로디라고 부르지 않는다. */
private val MelodyVariationTestUiState.steps: ListeningSteps
    get() = ListeningSteps(
        labels = if (sounding?.part == EarTestPart.SOLUTION) {
            listOf("처음 멜로디") + question.answer.sorted().map { it.text.name }
        } else {
            listOf("첫 번째 멜로디", "두 번째 멜로디")
        },
        current = (sounding?.step as? EarTestStep.Melody)?.order,
    )

private val EarTestLevel.asksAll: Boolean get() = maxVariationCount > 1

private val MelodyVariationTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "두 멜로디를 견줘 보세요"
        Phase.ANSWERING -> if (level.asksAll) "무엇이 바뀌었나요?" else "어떻게 바뀌었나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val MelodyVariationTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> level.guide
        Phase.ANSWERING ->
            (if (level.asksAll) "바뀐 것을 한 가지나 두 가지 고르고 확인을 누르세요." else "보기를 고르고 확인을 누르세요.") +
                "\n보기의 소리는 답을 확인한 뒤에 납니다."

        Phase.GRADED -> question.explanation + "\n보기를 누르면 같은 멜로디를 그 방식으로만 바꿔 들려줍니다."
    }

private val EarTestLevel.guide: String
    get() = when (this) {
        EarTestLevel.BEGINNER ->
            "짧은 멜로디에 이어지는 두 번째 멜로디가 그대로인지, 바뀌었다면 어떻게 바뀌었는지 고릅니다."

        EarTestLevel.INTERMEDIATE ->
            "짧은 멜로디에 이어지는 두 번째 멜로디가 어떻게 바뀌었는지 고릅니다.\n" +
                "뒤집음은 올라가던 곳에서 내려가고, 늘임은 모든 음이 두 배로 길어집니다."

        EarTestLevel.ADVANCED ->
            "짧은 멜로디에 이어지는 두 번째 멜로디에서 바뀐 것을 모두 고릅니다.\n" +
                "한 가지만 바뀌기도 하고, 두 가지가 함께 바뀌기도 합니다."
    }

@Preview
@Composable
private fun MelodyVariationTestScreenPreview() {
    JellyTubeTheme {
        MelodyVariationTestScreen(
            navigateToBack = {},
            data = MelodyVariationTestUiState(
                level = EarTestLevel.BEGINNER,
                question = nextMelodyVariationQuestion(EarTestLevel.BEGINNER, previous = null),
                phase = Phase.GRADED,
                chosenAnswers = setOf(MelodyVariation.MOVED),
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
