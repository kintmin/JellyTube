package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.creature
import com.kintmin.presentation.component.sea_creature.drawing.lightAndDrifts
import com.kintmin.presentation.component.sea_creature.drawing.water

/** 갓 만난 생물의 크기. 다음 생물에 가까워질수록 자리를 가득 채운다. */
private const val NEWCOMER_SCALE = .78f

/** 지금 함께하는 생물. 자란 만큼 커 보인다. */
@Composable
fun SeaCreatureTank(growth: SeaCreatureGrowth, modifier: Modifier = Modifier) =
    SeaCreatureTank(creature = growth.creature, modifier = modifier, scale = lerp(NEWCOMER_SCALE, 1f, growth.progress))

/** 사는 바다에 있는 생물. [isMoving] 이 아니면 물도 멈추고, [scale] 이 1 이면 자리를 가득 채운다. */
@Composable
fun SeaCreatureTank(creature: SeaCreature, modifier: Modifier = Modifier, isMoving: Boolean = true, scale: Float = 1f) {
    val path = remember { Path() }
    MovingCanvas(modifier = modifier.clipToBounds(), isMoving = isMoving) { seconds ->
        val pen = SeaPen(this, path)
        pen.water(creature.sea)
        if (isMoving) pen.lightAndDrifts(creature.sea, seconds)
        scale(scale) { pen.creature(creature, seconds) }
    }
}

/** 아직 만나지 못해 물속의 그림자로만 보이는 생물. */
@Composable
fun SeaCreatureShadow(creature: SeaCreature, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    val shadowColor = JellyTubeTheme.colors.overlayScrim
    val shadow = remember(shadowColor) { Paint().apply { colorFilter = ColorFilter.tint(shadowColor, BlendMode.SrcIn) } }
    MovingCanvas(modifier = modifier.clipToBounds(), isMoving = false) {
        val pen = SeaPen(this, path)
        pen.water(creature.sea)
        // 생물만 따로 모아 물들인다. 그대로 칠하면 겹친 자리가 더 어둡다.
        drawContext.canvas.withSaveLayer(size.toRect(), shadow) { pen.creature(creature, seconds = 0f) }
    }
}

@Preview
@Composable
private fun SeaCreatureTankPreview() {
    JellyTubeTheme {
        SeaCreatureTank(
            growth = SeaCreatureGrowth(lengthMillimeters = 4_200),
            modifier = Modifier
                .width(360.dp)
                .aspectRatio(1.8f),
        )
    }
}

@Preview
@Composable
private fun SeaCreatureShadowPreview() {
    JellyTubeTheme {
        Row {
            for (creature in listOf(SeaCreature.YOUNG_OCTOPUS, SeaCreature.ORCA)) {
                SeaCreatureShadow(
                    creature = creature,
                    modifier = Modifier
                        .width(120.dp)
                        .aspectRatio(1.4f),
                )
            }
        }
    }
}
