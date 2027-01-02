package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.animation.SoundRipples
import com.kintmin.presentation.component.sea_creature.SeaCreatureImage

/** 이보다 낮으면 무엇인지 알아볼 수 없어 그리지 않는다. */
private val MIN_HEIGHT = 48.dp

/** 자리에 견준 생물의 크기. 나머지는 물결이 퍼지고 맞혔을 때 커질 자리다. */
private const val CREATURE_RATIO = .72f

/** 함께하는 [creature] 의 뒤에서, 소리가 나는 동안 물결이 퍼진다. [scale] 은 그릴 때마다 읽는 생물의 배율이다. */
@Composable
internal fun ArcadeSceneView(
    creature: SeaCreature?,
    isSounding: Boolean,
    modifier: Modifier = Modifier,
    creatureRatio: Float = CREATURE_RATIO,
    scale: () -> Float = { 1f },
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        if (maxHeight < MIN_HEIGHT) return@BoxWithConstraints
        SoundRipples(
            modifier = Modifier.fillMaxSize(),
            isSounding = isSounding,
            innerRadius = minOf(maxWidth, maxHeight) / 5,
            color = JellyTubeTheme.colors.overlayContent,
        )
        if (creature != null) {
            SeaCreatureImage(
                modifier = Modifier.fillMaxSize(creatureRatio).graphicsLayer {
                    scaleX = scale()
                    scaleY = scale()
                },
                creature = creature,
                isMoving = true,
            )
        }
    }
}

@Preview
@Composable
private fun ArcadeSceneViewPreview() {
    JellyTubeTheme {
        ArcadeSceneView(modifier = Modifier.size(240.dp), creature = SeaCreature.BROWN_CROAKER, isSounding = true)
    }
}
