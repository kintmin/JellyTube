package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.creature

/** 바다 생물 하나. [isMoving] 이 아니면 멈춘 그림이다. */
@Composable
fun SeaCreatureImage(creature: SeaCreature, modifier: Modifier = Modifier, isMoving: Boolean = false) {
    val path = remember { Path() }
    MovingCanvas(modifier = modifier, isMoving = isMoving) { seconds -> SeaPen(this, path).creature(creature, seconds) }
}

/** 아직 만나지 못해 그림자로만 보이는 생물. */
@Composable
fun SeaCreatureShadow(creature: SeaCreature, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    val shadowColor = JellyTubeTheme.colors.overlayScrim
    val shadow = remember(shadowColor) { Paint().apply { colorFilter = ColorFilter.tint(shadowColor, BlendMode.SrcIn) } }
    MovingCanvas(modifier = modifier, isMoving = false) {
        // 생물을 따로 모아 물들인다. 그대로 칠하면 겹친 자리가 더 어둡다.
        drawContext.canvas.withSaveLayer(size.toRect(), shadow) { SeaPen(this, path).creature(creature, seconds = 0f) }
    }
}

@Preview
@Composable
private fun SeaCreatureImagePreview() {
    JellyTubeTheme {
        SeaCreatureImage(
            creature = SeaCreature.YOUNG_OCTOPUS,
            modifier = Modifier
                .background(JellyTubeTheme.colors.overlayScrim)
                .width(240.dp)
                .aspectRatio(1.6f),
            isMoving = true,
        )
    }
}

@Preview
@Composable
private fun SeaCreatureShadowPreview() {
    JellyTubeTheme {
        SeaCreatureShadow(
            creature = SeaCreature.ORCA,
            modifier = Modifier
                .width(240.dp)
                .aspectRatio(1.6f),
        )
    }
}
