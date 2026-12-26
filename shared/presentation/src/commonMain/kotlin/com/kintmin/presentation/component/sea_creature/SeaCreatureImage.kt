package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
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
