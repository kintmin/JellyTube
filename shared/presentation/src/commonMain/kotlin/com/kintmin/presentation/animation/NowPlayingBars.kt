package com.kintmin.presentation.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.artworkAccentFallback

private val BAR_WIDTH = 3.dp
private val BAR_GAP = 2.dp
private val BAR_MAX_HEIGHT = 16.dp

// 기둥마다 주기를 달리해 위상을 흩뜨린다. 같으면 세 기둥이 한 덩어리로 오르내린다.
private val BAR_PERIODS_MILLIS = listOf(600, 450, 750)

private const val MIN_LEVEL = 0.3f

// 한 번도 움직이지 않았을 때의 높이. 서로 달리 둬야 멈춘 기둥이 "현재 곡" 으로 읽힌다.
private val INITIAL_LEVELS = listOf(0.45f, 0.75f, 0.35f)

/** 기둥 굵기의 몇 배까지 번지는가. */
private const val GLOW_RADIUS_RATIO = 3f

/**
 * [isPlaying] 이 아니면 마지막으로 그린 높이에 그대로 선다 — 움직임이 재생/일시정지를 가르는
 * 신호다. [color] 는 앨범아트 대표색에서 끌어올린 강조색이고, 못 뽑았으면 호출부가 테마 색을
 * 넘긴다.
 */
@Composable
fun NowPlayingBars(
    modifier: Modifier = Modifier,
    isPlaying: Boolean,
    color: Color,
) {
    val glow = animatePlayingGlow(isPlaying)

    // 멈출 때 그 자리에 세우려면 마지막 높이를 들고 있어야 한다. snapshot state 로 두지 않는다 —
    // 쓰는 자리가 그리기 람다 안이라 매 프레임 무효화를 부른다.
    val levels = remember { INITIAL_LEVELS.toFloatArray() }

    if (!isPlaying) {
        // 기둥에는 애니메이션을 걸지 않는다. 걸면 보이지도 않는 변화로 프레임 클럭이 계속 깨어 있다.
        // 번짐은 빠지는 중일 수 있어 그 값만 읽는다 — 목표에 닿으면 스스로 멈춘다.
        Canvas(modifier = modifier) { drawNowPlayingBars(levels, color, glow.value) }
        return
    }

    val transition = rememberInfiniteTransition(label = "nowPlayingBars")
    val animations = BAR_PERIODS_MILLIS.map { periodMillis ->
        transition.animateFloat(
            initialValue = MIN_LEVEL,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = periodMillis, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "nowPlayingBar$periodMillis",
        )
    }

    Canvas(modifier = modifier) {
        // 프레임마다 바뀌는 값은 여기서만 읽는다. 바깥에서 읽으면 행 전체가 매 프레임 다시 그려진다.
        animations.forEachIndexed { index, animation -> levels[index] = animation.value }
        drawNowPlayingBars(levels, color, glow.value)
    }
}

private fun DrawScope.drawNowPlayingBars(levels: FloatArray, color: Color, glow: Float) {
    val barWidth = BAR_WIDTH.toPx()
    val gap = BAR_GAP.toPx()
    val maxHeight = BAR_MAX_HEIGHT.toPx()
    val totalWidth = (barWidth * levels.size) + (gap * (levels.size - 1))
    val startX = (size.width - totalWidth) / 2f
    val bottomY = (size.height + maxHeight) / 2f

    val bars = levels.mapIndexed { index, level ->
        val height = maxHeight * level.coerceIn(0f, 1f)
        val left = startX + (index * (barWidth + gap))
        Rect(left = left, top = bottomY - height, right = left + barWidth, bottom = bottomY)
    }

    bars.forEach { bar ->
        drawRect(color = color, topLeft = bar.topLeft, size = bar.size)
    }

    // 번짐을 기둥 위에 얹는다. 뒤에 깔면 가장 진한 중심이 기둥에 가려진다.
    if (glow > 0f) {
        val radius = barWidth * GLOW_RADIUS_RATIO
        bars.forEach { bar ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = GLOW_MAX_ALPHA * glow), Color.Transparent),
                    center = bar.center,
                    radius = radius,
                ),
                radius = radius,
                center = bar.center,
                blendMode = BlendMode.Plus,
            )
        }
    }
}

@Preview
@Composable
fun NowPlayingBarsPlayingPreview() {
    JellyTubeTheme {
        NowPlayingBars(
            modifier = Modifier.size(64.dp),
            isPlaying = true,
            color = artworkAccentFallback,
        )
    }
}

@Preview
@Composable
fun NowPlayingBarsPausedPreview() {
    JellyTubeTheme {
        NowPlayingBars(
            modifier = Modifier.size(64.dp),
            isPlaying = false,
            color = artworkAccentFallback,
        )
    }
}
