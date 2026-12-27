package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.ListeningStepsView
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.tonicName

/** 듣는 쪽. 고르는 쪽은 자리가 바뀌지 않게 따로 둔다. */
@Composable
internal fun ArcadeStagePane(
    data: ArcadeRunUiState,
    onClickClose: () -> Unit,
    sendIntent: (ArcadeRunIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        ArcadeHudView(depth = data.run.hitCount, livesLeft = data.run.livesLeft, onClickClose = onClickClose)
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            ArcadeSceneView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                creature = data.previousGrowth?.creature,
                isSounding = data.sounding != null,
                isHit = data.phase == Phase.GRADED && data.isCorrect,
            )
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = screenHorizontalMargin),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                data.steps?.let {
                    ListeningStepsView(modifier = Modifier.padding(bottom = 12.dp).alpha(if (data.showsSteps) 1f else 0f), steps = it)
                }
                ArcadeStatusView(data = data)
            }
        }
        // 버튼이 없는 동안에도 자리를 비워 둔다. 메우면 글과 그림이 오르내린다.
        Box(modifier = Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            when {
                data.canListenAgain -> StageButton(isReplay = true, text = data.listenAgainText) {
                    sendIntent(ArcadeRunIntent.OnClickListenAgain)
                }

                data.canSkip -> StageButton(isReplay = false, text = if (data.phase == Phase.INTRO) "바로 문제 듣기" else "바로 넘어가기") {
                    sendIntent(ArcadeRunIntent.OnClickSkip)
                }
            }
        }
    }
}

@Composable
private fun StageButton(isReplay: Boolean, text: String, onClick: () -> Unit) {
    TextButton(colors = JellyTubeButtonColors.text(), onClick = onClick) {
        Icon(
            modifier = Modifier.padding(end = 4.dp).size(18.dp),
            imageVector = if (isReplay) Icons.Rounded.Replay else Icons.Rounded.SkipNext,
            contentDescription = null,
        )
        Text(text = text)
    }
}

/** 처음에는 앞 문제의 으뜸음을 이어 쓰더라도, 다시 들을 때는 으뜸음부터 들려준다. */
private val ArcadeRunUiState.listenAgainText: String
    get() {
        val question = question
        return if (stage.keepsTonic && question is ChoiceQuestion.Pitches) {
            "'${question.question.tonality.tonicName}'부터 다시 듣기"
        } else {
            "다시 듣기"
        }
    }

/** 음을 맞히는 문제는 소개와 풀이에서 이 차례로 울리지 않는다. */
private val ArcadeRunUiState.showsSteps: Boolean get() = phase == Phase.ASKING || question !is ChoiceQuestion.Pitches

private val ArcadeRunUiState.steps: ListeningSteps?
    get() = when (val question = question) {
        is ChoiceQuestion.Pitches -> ListeningSteps(
            labels = listOf(TONIC_CHORDS_LABEL, question.question.tonality.tonicName, "맞힐 음"),
            current = when (sounding?.step) {
                EarTestStep.TonicChords -> 0
                EarTestStep.Tonic -> 1
                EarTestStep.Asked -> 2
                else -> null
            },
        )

        is ChoiceQuestion.MelodyVariations -> ListeningSteps(
            labels = listOf("첫 번째 멜로디", "두 번째 멜로디"),
            current = (sounding?.step as? EarTestStep.Melody)?.order,
        )

        else -> null
    }

@Preview
@Composable
private fun ArcadeStagePanePreview() {
    JellyTubeTheme { ArcadeStagePane(data = ArcadeRunUiState.of(game = null), onClickClose = {}, sendIntent = {}) }
}

@Preview
@Composable
private fun StageButtonPreview() {
    JellyTubeTheme { StageButton(isReplay = true, text = "다시 듣기", onClick = {}) }
}
