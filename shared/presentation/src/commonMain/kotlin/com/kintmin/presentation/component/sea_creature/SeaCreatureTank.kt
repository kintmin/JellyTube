package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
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
import com.kintmin.presentation.component.sea_creature.drawing.water

/** 갓 만난 생물의 크기. 다음 생물에 가까워질수록 자리를 가득 채운다. */
private const val NEWCOMER_SCALE = .78f

/** 지금 생물이 사는 바다에서 헤엄치는 자리. */
@Composable
fun SeaCreatureTank(growth: SeaCreatureGrowth, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    MovingCanvas(modifier = modifier.clipToBounds()) { seconds ->
        val pen = SeaPen(this, path)
        pen.water(growth.creature.sea, seconds)
        scale(lerp(NEWCOMER_SCALE, 1f, growth.progress)) { pen.creature(growth.creature, seconds) }
    }
}

@Preview
@Composable
private fun SeaCreatureTankPreview() {
    JellyTubeTheme {
        SeaCreatureTank(
            growth = SeaCreatureGrowth(SeaCreature.BOTTLENOSE_DOLPHIN.metAtMillimeters),
            modifier = Modifier
                .width(360.dp)
                .aspectRatio(1.8f),
        )
    }
}
