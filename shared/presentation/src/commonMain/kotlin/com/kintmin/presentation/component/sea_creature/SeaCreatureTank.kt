package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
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
fun SeaCreatureTank(growth: SeaCreatureGrowth, modifier: Modifier = Modifier, contentPadding: PaddingValues = PaddingValues()) =
    SeaCreatureTank(
        creature = growth.creature,
        modifier = modifier,
        contentPadding = contentPadding,
        scale = lerp(NEWCOMER_SCALE, 1f, growth.progress),
    )

/** 사는 바다에 있는 생물. [contentPadding] 에는 물만 두고, [scale] 이 1 이면 생물이 남은 자리를 가득 채운다. */
@Composable
fun SeaCreatureTank(
    creature: SeaCreature,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    scale: Float = 1f,
) {
    val path = remember { Path() }
    MovingCanvas(modifier = modifier.clipToBounds()) { seconds ->
        val pen = SeaPen(this, path)
        pen.water(creature.sea)
        pen.lightAndDrifts(creature.sea, seconds)
        inset(
            left = contentPadding.calculateLeftPadding(layoutDirection).toPx(),
            top = contentPadding.calculateTopPadding().toPx(),
            right = contentPadding.calculateRightPadding(layoutDirection).toPx(),
            bottom = contentPadding.calculateBottomPadding().toPx(),
        ) {
            scale(scale) { pen.creature(creature, seconds) }
        }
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
