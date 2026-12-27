package com.kintmin.presentation.ui.ear_training.rhythm_test

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.rule.feature
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.presentation.ui.ear_training.RHYTHM_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.common.CountdownView
import com.kintmin.presentation.ui.ear_training.common.EarTestScaffold
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.LevelChipsView
import com.kintmin.presentation.ui.ear_training.label
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RhythmTestScreen(navigateToBack: () -> Unit) {
    val viewModel = koinViewModel<RhythmTestViewModel>()
    val data by viewModel.uiState.collectAsState()
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.sendIntent(RhythmTestIntent.OnStop) }
    RhythmTestScreen(navigateToBack = navigateToBack, data = data, sendIntent = viewModel::sendIntent)
}

@Composable
fun RhythmTestScreen(
    navigateToBack: () -> Unit,
    data: RhythmTestUiState,
    sendIntent: (RhythmTestIntent) -> Unit,
) {
    Box {
        EarTestScaffold(
            title = data.question.test.label,
            overline = if (data.phase == Phase.READY) RHYTHM_LISTENING_NAME else data.level.label,
            data = data,
            statusTitle = data.statusTitle,
            statusDescription = data.statusDescription,
            onClickBack = navigateToBack,
            onClickProceed = { sendIntent(RhythmTestIntent.OnClickProceed) },
            onClickPart = { sendIntent(RhythmTestIntent.OnClickListen(it)) },
            choices = { modifier ->
                RhythmGridView(
                    modifier = modifier,
                    question = data.question,
                    isReady = data.phase == Phase.READY,
                    isEditable = data.phase == Phase.ANSWERING,
                    markOf = data::markOf,
                    soundingCells = data.soundingCells,
                    onClickCell = { sendIntent(RhythmTestIntent.OnClickCell(it)) },
                )
            },
            aboveChoices = if (data.phase == Phase.READY) {
                { LevelChipsView(selected = data.level, onSelect = { sendIntent(RhythmTestIntent.OnSelectLevel(it)) }) }
            } else {
                null
            },
        )
        CountdownView(modifier = Modifier.align(Alignment.Center), countdown = data.sounding?.countdown)
    }
}

internal val RhythmTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "리듬을 듣고 옮겨 찍으세요"
        Phase.ANSWERING -> if (sounding?.isLeadIn == true) "예비 박입니다" else "어느 칸에서 울렸나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

internal val RhythmTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> guide
        Phase.ANSWERING -> "${if (question.test == RhythmTest.MELODY) "음이 시작한 칸" else "소리가 난 칸"}을 모두 채우고 확인을 누르세요. 채운 칸을 다시 누르면 비워집니다."
        Phase.GRADED -> if (isCorrect) {
            "소리가 난 칸을 모두 맞혔습니다.\n${question.feature.description}"
        } else {
            val missedCount = (question.answer - chosenHits).size
            val wrongCount = (chosenHits - question.answer).size
            val marks = listOfNotNull(
                "놓친 칸 ${missedCount}개(테두리)".takeIf { missedCount > 0 },
                "잘못 채운 칸 ${wrongCount}개(X)".takeIf { wrongCount > 0 },
            ).joinToString()
            "$marks\n${question.feature.description}\n풀이는 채운 리듬을 먼저, 정답을 나중에 들려줍니다."
        }
    }

private val RhythmTestUiState.guide: String
    get() {
        val beatCells = "한 박은 ${if (question.cellsPerBeat == 4) "네" else "두"} 칸입니다."
        return when (question.test) {
            RhythmTest.DRUMS -> {
                val sounds = if (question.lines.size > 1) {
                    "탁 하는 스네어와 쿵 하는 킥이 울린 칸을 줄마다 채웁니다."
                } else {
                    "스네어가 울린 칸을 채웁니다."
                }
                "메트로놈이 네 번 울린 뒤 드럼으로 리듬 한 마디가 나옵니다. 메트로놈은 박을 알려 줄 뿐 답이 아닙니다.\n$beatCells $sounds"
            }

            RhythmTest.MELODY ->
                "하이햇이 네 번 울린 뒤 멜로디 한 마디가 나옵니다. 하이햇은 박을 알려 줄 뿐 답이 아닙니다.\n" +
                    "$beatCells 음의 높이는 묻지 않습니다. 음이 시작한 칸을 채웁니다."
        }
    }

@Preview
@Composable
private fun RhythmTestScreenPreview() {
    JellyTubeTheme {
        RhythmTestScreen(
            navigateToBack = {},
            data = RhythmTestUiState(
                level = EarTestLevel.BEGINNER,
                question = nextRhythmQuestion(RhythmTest.DRUMS, EarTestLevel.BEGINNER, previous = null),
                phase = Phase.GRADED,
                chosenHits = setOf(RhythmHit(RhythmLine.SNARE, 0)),
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
