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
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.lightAndDrifts

/** 물속에 내려오는 빛과 떠다니는 알갱이. 바탕의 물은 부르는 쪽이 칠한다. */
@Composable
fun SeaLight(modifier: Modifier = Modifier, isMoving: Boolean = true) {
    val path = remember { Path() }
    MovingCanvas(modifier = modifier, isMoving = isMoving) { seconds -> SeaPen(this, path).lightAndDrifts(Sea.COAST, seconds) }
}

@Preview
@Composable
private fun SeaLightPreview() {
    JellyTubeTheme {
        SeaLight(modifier = Modifier.background(JellyTubeTheme.colors.accentDeep).width(320.dp).aspectRatio(2f))
    }
}
