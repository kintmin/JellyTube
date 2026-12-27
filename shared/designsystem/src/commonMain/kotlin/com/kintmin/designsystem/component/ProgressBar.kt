package com.kintmin.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/** 목표까지 온 만큼을 끊기지 않는 한 줄로 보여 준다. [progress] 가 null 이면 얼마나 남았는지 몰라 좌우로 흐른다. */
@Composable
fun ProgressBar(progress: Float?, modifier: Modifier = Modifier, color: Color = JellyTubeProgressIndicatorDefaults.color) {
    // M3 는 바탕을 채운 쪽과 떼어 그려 막대가 끊긴다. 바탕을 M3 에 맡기지 않고 뒤에 한 줄로 깐다.
    val barModifier = modifier.height(4.dp).background(JellyTubeTheme.colors.overlayContentFaint, CircleShape)
    if (progress == null) {
        LinearProgressIndicator(modifier = barModifier, color = color, trackColor = Color.Transparent)
    } else {
        LinearProgressIndicator(
            modifier = barModifier,
            progress = { progress },
            color = color,
            trackColor = Color.Transparent,
            drawStopIndicator = {},
        )
    }
}
