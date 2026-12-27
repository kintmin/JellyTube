package com.kintmin.presentation.ui.ear_training.meter_test

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.rule.meters
import com.kintmin.domain.ear_training.rule.nextMeterQuestion
import com.kintmin.presentation.ui.ear_training.METER_TEST_NAME
import com.kintmin.presentation.ui.ear_training.RHYTHM_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.AnswerChoicesView
import com.kintmin.presentation.ui.ear_training.common.BeatNumberText
import com.kintmin.presentation.ui.ear_training.common.BeatPulseView
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.LevelChipsView
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

private val METER_MIN_WIDTH = 88.dp

@Composable
fun MeterTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<MeterTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(MeterTestIntent.OnStop) }
    MeterTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun MeterTestScreen(
    navigateToBack: () -> Unit,
    data: MeterTestUiState,
    sendIntent: (MeterTestIntent) -> Unit,
) {
    Box {
        EarTestScaffold(
            title = METER_TEST_NAME,
            overline = if (data.phase == Phase.READY) RHYTHM_LISTENING_NAME else data.level.label,
            data = data,
            statusTitle = data.statusTitle,
            statusDescription = data.statusDescription,
            onClickBack = navigateToBack,
            onClickProceed = { sendIntent(MeterTestIntent.OnClickProceed) },
            onClickPart = { sendIntent(MeterTestIntent.OnClickListen(it)) },
            choices = { modifier ->
                AnswerChoicesView(
                    modifier = modifier,
                    choices = data.level.meters,
                    textOf = { ChoiceText(name = it.label, detail = it.groupText, spoken = it.spokenLabel) },
                    minChoiceWidth = METER_MIN_WIDTH,
                    enabled = data.phase != Phase.READY,
                    markOf = data::markOf,
                    onClickChoice = { sendIntent(MeterTestIntent.OnClickMeter(it)) },
                )
            },
            aboveChoices = if (data.phase == Phase.READY) {
                { LevelChipsView(selected = data.level, onSelect = { sendIntent(MeterTestIntent.OnSelectLevel(it)) }) }
            } else {
                null
            },
        )
        BeatPulseView(
            // 읽어 주면 들을 소리와 겹친다.
            modifier = Modifier.align(Alignment.Center).clearAndSetSemantics {},
            beat = data.sounding?.countedBeat,
        ) { BeatNumberText(text = "${it.number}", isEmphasized = it.isStrong) }
    }
}

private val MeterTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "박자를 세어 보세요"
        Phase.ANSWERING -> "몇 박자인가요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val MeterTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> {
            val clue = when (level) {
                EarTestLevel.BEGINNER -> "가장 센 박에서 다음 센 박까지 세어 보세요. 3박자는 둘씩, 6/8박자는 셋씩 묶입니다."
                EarTestLevel.INTERMEDIATE -> "멜로디가 센박을 비켜 가기도 합니다. 멜로디보다 드럼과 화음을 따라 세어 보세요."
                EarTestLevel.ADVANCED -> "드럼이 없고 멜로디가 센박을 자주 비켜 갑니다. 베이스가 울리고 화음이 바뀌는 때를 들어 보세요."
            }
            "몇 마디를 듣고 박자를 맞힙니다. 빠르기와 마디 수는 문제마다 바뀝니다.\n$clue"
        }

        Phase.ANSWERING -> "보기를 고르고 확인을 누르세요.\n보기의 소리는 답을 확인한 뒤에 납니다."
        Phase.GRADED -> sounding?.countedBeat?.meter?.let(::countingLineOf) ?: run {
            val solution = if (isCorrect) "박을 세며 다시 들려줍니다." else "같은 화음을 고른 박자로 먼저, 정답으로 나중에 들려줍니다."
            val chosenLine = if (isCorrect) "" else "고른 답: ${chosen?.label}\n"
            "정답: ${question.answer.label}\n$chosenLine${question.answer.countingText}\n풀이는 $solution"
        }
    }

/** 세는 숫자가 화면 가운데에 크게 놓여, 작은 화면에서는 긴 풀이와 겹친다. */
private fun MeterTestUiState.countingLineOf(meter: Meter): String =
    "${if (meter == question.answer) "정답" else "고른 답"} ${meter.label}를 셉니다."

@Preview
@Composable
private fun MeterTestScreenPreview() {
    JellyTubeTheme {
        MeterTestScreen(
            navigateToBack = {},
            data = MeterTestUiState(
                level = EarTestLevel.INTERMEDIATE,
                question = nextMeterQuestion(EarTestLevel.INTERMEDIATE, previous = null),
                phase = Phase.GRADED,
                chosen = Meter.THREE,
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
