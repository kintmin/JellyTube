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
import com.kintmin.domain.ear_training.model.RhythmDrum
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.presentation.ui.ear_training.RHYTHM_LISTENING_NAME
import com.kintmin.presentation.ui.ear_training.RHYTHM_TEST_NAME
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
            title = RHYTHM_TEST_NAME,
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
                    onClickCell = { sendIntent(RhythmTestIntent.OnClickCell(it)) },
                )
            },
            aboveChoices = if (data.phase == Phase.READY) {
                { LevelChipsView(selected = data.level, onSelect = { sendIntent(RhythmTestIntent.OnSelectLevel(it)) }) }
            } else {
                null
            },
        )
        data.sounding?.countdown?.let { CountdownView(modifier = Modifier.align(Alignment.Center), countdown = it) }
    }
}

private val RhythmTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "리듬을 듣고 옮겨 찍으세요"
        Phase.ANSWERING -> if (sounding?.isLeadIn == true) "예비 박입니다" else "어느 칸에서 울렸나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

private val RhythmTestUiState.statusDescription: String
    get() = when (phase) {
        Phase.READY -> level.guide
        Phase.ANSWERING -> "소리가 난 칸을 모두 채우고 확인을 누르세요. 채운 칸을 다시 누르면 비워집니다."
        Phase.GRADED -> if (isCorrect) {
            "소리가 난 칸을 모두 맞혔습니다."
        } else {
            val missedCount = (question.answer - chosenHits).size
            val wrongCount = (chosenHits - question.answer).size
            listOfNotNull(
                "놓친 칸 ${missedCount}개는 테두리와 체크로 표시했습니다.".takeIf { missedCount > 0 },
                "잘못 채운 칸 ${wrongCount}개는 X로 표시했습니다.".takeIf { wrongCount > 0 },
                "풀이는 채운 리듬을 먼저, 정답을 나중에 들려줍니다.",
            ).joinToString("\n")
        }
    }

private val EarTestLevel.guide: String
    get() {
        val counting = "메트로놈이 네 번 울린 뒤 드럼으로 리듬 한 마디가 나옵니다. 메트로놈은 박을 알려 줄 뿐 답이 아닙니다."
        return when (this) {
            EarTestLevel.BEGINNER -> "$counting\n한 박은 두 칸입니다. 스네어가 울린 칸을 채웁니다."
            EarTestLevel.INTERMEDIATE -> "$counting\n한 박은 네 칸입니다. 스네어가 울린 칸을 채웁니다."
            EarTestLevel.ADVANCED -> "$counting\n한 박은 두 칸입니다. 탁 하는 스네어와 쿵 하는 킥이 울린 칸을 줄마다 채웁니다."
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
                question = nextRhythmQuestion(EarTestLevel.BEGINNER, previous = null),
                phase = Phase.GRADED,
                chosenHits = setOf(RhythmHit(RhythmDrum.SNARE, 0)),
                gradedCount = 3,
                correctCount = 2,
            ),
            sendIntent = {},
        )
    }
}
