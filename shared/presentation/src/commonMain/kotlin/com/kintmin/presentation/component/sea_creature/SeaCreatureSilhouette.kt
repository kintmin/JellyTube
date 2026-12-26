package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.creature

/** 아직 만나지 못한 생물의 그림자. */
@Composable
fun SeaCreatureSilhouette(creature: SeaCreature, color: Color, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    // 따로 그린 그림에 색을 입힌다. 층을 나누지 않으면 뒤의 배경까지 물든다.
    Canvas(modifier = modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        SeaPen(this, path).creature(creature, seconds = 0f)
        drawRect(color, blendMode = BlendMode.SrcIn)
    }
}

@Preview
@Composable
private fun SeaCreatureSilhouettePreview() {
    JellyTubeTheme {
        SeaCreatureSilhouette(
            creature = SeaCreature.SPINY_LOBSTER,
            color = JellyTubeTheme.colors.overlayContent,
            modifier = Modifier
                .width(240.dp)
                .aspectRatio(1.6f),
        )
    }
}
