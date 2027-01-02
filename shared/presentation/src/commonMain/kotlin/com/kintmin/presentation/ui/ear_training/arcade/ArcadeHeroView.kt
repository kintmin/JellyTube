package com.kintmin.presentation.ui.ear_training.arcade

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.South
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.presentation.ui.ear_training.arcade_run.AirBubbles
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeSceneView

/** 더 높이면 게임이 모두 첫 화면에 들어가지 않는다. */
internal val ARCADE_SCENE_HEIGHT = 92.dp

private val PICTURE_SIZE = DpSize(104.dp, 78.dp)

/** 맞혔을 때 커질 자리를 비워 두지 않아도 된다. */
private const val CREATURE_RATIO = .92f

/** 골라 둔 게임. 물속에 생물과 게임의 그림을 나란히 놓고, 그 게임이 묻는 소리를 미리 들려준다. */
@Composable
internal fun ArcadeHeroView(data: ArcadeUiState, onClickSample: (Int) -> Unit, modifier: Modifier = Modifier) {
    val best = data.bests[data.selected]
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(modifier = Modifier.fillMaxWidth().height(ARCADE_SCENE_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
            ArcadeSceneView(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                creature = data.creature,
                isSounding = data.playingSample != null,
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
            modifier = Modifier.padding(horizontal = screenHorizontalMargin, vertical = 12.dp).heightIn(min = ARCADE_SAMPLE_MIN_HEIGHT),
            contentAlignment = Alignment.Center,
        ) {
            if (data.samples.isEmpty()) {
                MixRules()
            } else {
                ArcadeSamplesView(data = data, onClickSample = onClickSample)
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

@Preview
@Composable
private fun ArcadeHeroViewPreview() {
    JellyTubeTheme {
        ArcadeHeroView(
            data = ArcadeUiState.of(ArcadeGame.CADENCE).copy(creature = SeaCreature.YOUNG_OCTOPUS, playingSample = 0),
            onClickSample = {},
        )
    }
}

@Preview
@Composable
private fun MixRulesPreview() {
    JellyTubeTheme { MixRules() }
}
