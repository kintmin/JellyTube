package com.kintmin.presentation.animation

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import kotlin.math.sin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

/** 한 장을 그리고 쉬는 시간. 60Hz 화면에서 한 장씩 걸러 1초에 30장이 된다. */
private const val REST_MILLIS = 25L

/**
 * 스스로 움직이는 그림. [draw] 는 움직인 시간(초)을 받아 그때의 모습을 그린다.
 * [isMoving] 이 아니거나, 화면에 보이지 않거나, 기기에서 애니메이션을 껐으면 멈춘다.
 */
@Composable
fun MovingCanvas(modifier: Modifier = Modifier, isMoving: Boolean = true, draw: DrawScope.(seconds: Float) -> Unit) {
    var isVisible by remember { mutableStateOf(false) }
    var seconds by remember { mutableFloatStateOf(0f) }
    val isRunning = isMoving && isVisible

    LaunchedEffect(isRunning) {
        if (!isRunning || currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var previousMillis = withInfiniteAnimationFrameMillis { it }
        while (true) {
            delay(REST_MILLIS)
            withInfiniteAnimationFrameMillis { frameMillis ->
                seconds += (frameMillis - previousMillis) / 1000f
                previousMillis = frameMillis
            }
        }
    }

    Canvas(
        modifier = modifier
            .onVisibilityChanged(minFractionVisible = 0f) { isVisible = it }
            // 층을 나누지 않으면 한 장마다 둘레의 글과 배경까지 다시 그린다. 멈춘 그림은 한 번 칠한 것을 두고 쓴다.
            .graphicsLayer { if (!isMoving) compositingStrategy = CompositingStrategy.Offscreen },
    ) { draw(seconds) }
}

@Preview
@Composable
private fun MovingCanvasPreview() {
    JellyTubeTheme {
        val color = JellyTubeTheme.colors.overlayContent
        MovingCanvas(modifier = Modifier.size(120.dp)) { seconds ->
            drawCircle(color, radius = size.minDimension * (.3f + .1f * sin(seconds * 2)))
        }
    }
}
