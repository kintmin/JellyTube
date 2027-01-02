package com.kintmin.presentation.ui.ear_training.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.South
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.presentation.ui.ear_training.arcade_run.AirBubbles
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeSceneView
import com.kintmin.presentation.ui.ear_training.common.waterCardFill

private val PICTURE_SIZE = DpSize(104.dp, 78.dp)
private val SAMPLE_MIN_HEIGHT = 48.dp

/** 맞혔을 때 커질 자리를 비워 두지 않아도 된다. */
private const val CREATURE_RATIO = .92f

/** 골라 둔 게임. 높이 [sceneHeight] 의 물속에 생물과 게임의 그림을 나란히 놓고, 그 게임이 묻는 소리를 미리 들려준다. */
@Composable
internal fun ArcadeHeroView(data: ArcadeUiState, sceneHeight: Dp, onClickSample: (Int) -> Unit, modifier: Modifier = Modifier) {
    val best = data.bests[data.selected]
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth().height(sceneHeight), verticalAlignment = Alignment.CenterVertically) {
            ArcadeSceneView(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                creature = data.creature,
                isSounding = data.playingSample != null,
                isHit = false,
                creatureRatio = CREATURE_RATIO,
            )
            if (data.selected != null) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    ArcadeGamePicture(modifier = Modifier.size(PICTURE_SIZE), game = data.selected)
                }
            }
        }
        Text(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin).semantics { heading() },
            text = data.selected?.title ?: MIX_TITLE,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = best?.let(::arcadeBestText) ?: "첫 잠수를 기다립니다",
            style = MaterialTheme.typography.titleSmall,
            color = JellyTubeTheme.colors.accentLight,
        )
        Box(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 8.dp).heightIn(min = SAMPLE_MIN_HEIGHT),
            contentAlignment = Alignment.Center,
        ) {
            if (data.samples.isEmpty()) {
                MixRules()
            } else {
                Row(modifier = Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.samples.forEachIndexed { index, sample ->
                        SampleButton(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            text = sample.text,
                            isPlaying = index == data.playingSample,
                            onClick = { onClickSample(index) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MixRules(modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(modifier = Modifier.size(20.dp), imageVector = Icons.Rounded.South, contentDescription = null)
            Text(text = "맞히면 1m", style = MaterialTheme.typography.labelLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AirBubbles(livesLeft = ArcadeRun.LIVES)
            Text(text = "세 번 틀리면 끝", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SampleButton(text: String, isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    Surface(
        modifier = modifier.semantics {
            contentDescription = "$text, 듣기"
            if (isPlaying) stateDescription = "재생 중, 누르면 멈춤"
        },
        onClick = onClick,
        shape = CircleShape,
        color = if (isPlaying) waterCardFill else Color.Transparent,
        contentColor = colors.overlayContent,
        border = if (isPlaying) BorderStroke(3.dp, colors.overlayContent) else BorderStroke(1.dp, colors.overlayContentMuted),
    ) {
        Row(
            modifier = Modifier.heightIn(min = SAMPLE_MIN_HEIGHT).padding(horizontal = 12.dp, vertical = 6.dp).clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
            )
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview
@Composable
private fun ArcadeHeroViewPreview() {
    JellyTubeTheme {
        ArcadeHeroView(
            data = ArcadeUiState.of(ArcadeGame.CADENCE).copy(creature = SeaCreature.YOUNG_OCTOPUS, playingSample = 0),
            sceneHeight = 128.dp,
            onClickSample = {},
        )
    }
}

@Preview
@Composable
private fun MixRulesPreview() {
    JellyTubeTheme { MixRules() }
}

@Preview
@Composable
private fun SampleButtonPreview() {
    JellyTubeTheme { SampleButton(text = "완전히 끝난다", isPlaying = true, onClick = {}) }
}
