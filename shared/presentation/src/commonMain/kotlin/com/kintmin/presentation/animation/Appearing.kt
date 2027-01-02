package com.kintmin.presentation.animation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

/** [isVisible] 이 되면 살짝 떠오르며 나타난다. 그 전에도 자리를 차지해, 먼저 나온 것이 밀리지 않는다. */
@Composable
fun Appearing(isVisible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val progress by animateFloatAsState(targetValue = if (isVisible) 1f else 0f, animationSpec = tween(500), label = "appearing")
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = progress
                translationY = 18.dp.toPx() * (1 - progress)
            }
            .then(if (isVisible) Modifier else Modifier.clearAndSetSemantics {}),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Preview
@Composable
private fun AppearingPreview() {
    JellyTubeTheme { Appearing(isVisible = true) { Text("닭새우") } }
}
