package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.musictheory.Pitch
import com.kintmin.presentation.component.piano.PianoKeyLayout
import com.kintmin.presentation.layout.isLandscapeWindow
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
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val creature = data.previousGrowth?.creature
                val secondsSinceHit = rememberSecondsSinceHit(data.run.hitCount)
                ArcadeSceneView(
                    modifier = Modifier.fillMaxSize(),
                    creature = creature,
                    isSounding = data.sounding != null,
                    scale = { hitSwellAt(secondsSinceHit.value) },
                )
                if (creature != null) {
                    ArcadeHitView(
                        modifier = Modifier.fillMaxSize(),
                        seconds = secondsSinceHit,
                        sea = creature.sea,
                        // 고르는 쪽이 세로에서는 아래, 가로에서는 오른쪽에 있다.
                        from = if (isLandscapeWindow()) Offset(1f, .5f) else Offset(data.question.answerPosition, 1f),
                    )
                }
            }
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
                data.canListenAgain -> StageButton(isReplay = true, text = "다시 듣기") {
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

/** 정답을 누르는 자리의 가로 위치. 답하는 자리의 너비에 대한 비율이다. */
private val ArcadeQuestion.answerPosition: Float
    get() = when (this) {
        is ArcadeQuestion.Grid -> .5f
        is ArcadeQuestion.Choice -> when (val question = question) {
            is ChoiceQuestion.Pitches ->
                PianoKeyLayout(range = 0 until Pitch.SEMITONES_PER_OCTAVE, width = 1f).centerOf(question.keys[question.answerIndex])

            else -> (question.answerIndex + .5f) / question.choiceNames.size
        }
    }

/** 음을 맞히는 문제는 소개와 풀이에서 이 차례로 울리지 않는다. */
private val ArcadeRunUiState.showsSteps: Boolean
    get() = phase == Phase.ASKING || (question as? ArcadeQuestion.Choice)?.question !is ChoiceQuestion.Pitches

private val ArcadeRunUiState.steps: ListeningSteps?
    get() = when (val question = (question as? ArcadeQuestion.Choice)?.question) {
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
