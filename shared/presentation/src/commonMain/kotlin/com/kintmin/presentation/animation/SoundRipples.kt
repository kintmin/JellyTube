package com.kintmin.presentation.animation

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme

private const val RIPPLE_COUNT = 3
private const val RIPPLE_MILLIS = 1800f
private val RIPPLE_WIDTH = 2.dp

/** [isSounding] 인 동안 반지름 [innerRadius] 에서 시작해 [modifier] 의 크기까지 퍼지는 물결. 그치면 퍼지던 것만 옅어진다. */
@Composable
fun SoundRipples(isSounding: Boolean, innerRadius: Dp, color: Color, modifier: Modifier = Modifier) {
    val strength = animatePlayingGlow(isSounding)
    var elapsedMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isSounding) {
        if (isSounding) elapsedMillis = 0L
        var previousMillis = -1L
        // 다 옅어진 뒤에도 프레임을 받으면 보이지 않는 변화로 프레임 클럭이 계속 깨어 있다.
        while (isSounding || strength.value > 0f) {
            withInfiniteAnimationFrameMillis { frameMillis ->
                if (previousMillis >= 0L) elapsedMillis += frameMillis - previousMillis
                previousMillis = frameMillis
            }
        }
    }

    Canvas(modifier = modifier) {
        val outerRadius = size.minDimension / 2
        repeat(RIPPLE_COUNT) { index ->
            val sinceBorn = elapsedMillis - index * RIPPLE_MILLIS / RIPPLE_COUNT
            if (sinceBorn < 0f) return@repeat
            val spread = sinceBorn % RIPPLE_MILLIS / RIPPLE_MILLIS
            drawCircle(
                color = color.copy(alpha = color.alpha * (1f - spread) * strength.value),
                radius = innerRadius.toPx() + (outerRadius - innerRadius.toPx()) * spread,
                style = Stroke(width = RIPPLE_WIDTH.toPx()),
            )
        }
    }
}

@Preview
@Composable
private fun SoundRipplesPreview() {
    JellyTubeTheme {
        SoundRipples(
            modifier = Modifier.size(200.dp),
            isSounding = true,
            innerRadius = 36.dp,
            color = JellyTubeTheme.colors.overlayContent,
        )
    }
}
