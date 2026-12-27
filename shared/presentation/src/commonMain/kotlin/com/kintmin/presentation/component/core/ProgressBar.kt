package com.kintmin.presentation.component.core

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme

private val BAR_HEIGHT = 4.dp

/** 목표까지 온 만큼을 끊기지 않는 한 줄로 보여 준다. */
@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = JellyTubeProgressIndicatorDefaults.color) {
    LinearProgressIndicator(
        modifier = modifier.height(BAR_HEIGHT),
        progress = { progress },
        color = color,
        // 기본 바탕색은 카드의 색과 같아 보이지 않는다.
        trackColor = JellyTubeTheme.colors.overlayContentFaint,
        // 0 이면 채운 쪽과 남은 쪽의 둥근 끝이 맞닿아 홈이 팬다. 두께만큼 겹쳐야 이어져 보인다.
        gapSize = -BAR_HEIGHT,
        drawStopIndicator = {},
    )
}

@Preview
@Composable
private fun ProgressBarPreview() {
    JellyTubeTheme { ProgressBar(modifier = Modifier.fillMaxWidth(), progress = .4f) }
}
