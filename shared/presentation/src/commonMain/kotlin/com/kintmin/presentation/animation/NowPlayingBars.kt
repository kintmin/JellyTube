package com.kintmin.presentation.animation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.artwork.artworkAccentFallback
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme

private val BAR_WIDTH = 3.dp
private val BAR_GAP = 2.dp
private val BAR_MAX_HEIGHT = 16.dp

// 기둥마다 주기를 달리해 위상을 흩뜨린다. 같으면 세 기둥이 한 덩어리로 오르내린다.
private val BAR_PERIODS_MILLIS = listOf(600, 450, 750)

private const val MIN_LEVEL = 0.3f

// 한 번도 움직이지 않았을 때의 위상. 서로 달리 둬야 멈춘 기둥이 "현재 곡" 으로 읽힌다.
private val INITIAL_PHASES = listOf(0.1f, 0.25f, 0.05f)

/** 기둥 굵기의 몇 배까지 번지는가. */
private const val GLOW_RADIUS_RATIO = 3f

/**
 * [isPlaying] 이 아니면 선 자리에 그대로 멈추고, 다시 켜지면 그 자리에서 이어 오른다 — 움직임이
 * 재생/일시정지를 가르는 신호다. [color] 는 앨범아트 대표색에서 끌어올린 강조색이고, 못 뽑았으면
 * 호출부가 테마 색을 넘긴다.
 */
@Composable
fun NowPlayingBars(
    modifier: Modifier = Modifier,
    isPlaying: Boolean,
    color: Color,
) {
    val glow = animatePlayingGlow(isPlaying)

    // 멈춤과 재개가 같은 자리에서 이어지려면 높이가 아니라 위상을 들고 있어야 한다.
    val phases = remember {
        List(BAR_PERIODS_MILLIS.size) { mutableFloatStateOf(INITIAL_PHASES[it]) }
    }

    // 멈추면 프레임을 받지 않는다. 받으면 보이지도 않는 변화로 프레임 클럭이 계속 깨어 있다.
    if (isPlaying) {
        LaunchedEffect(Unit) {
            // 멈춰 있던 동안을 위상에 넣지 않으려고 첫 프레임은 기준점만 잡는다.
            var previousMillis = -1L
            while (true) {
                withInfiniteAnimationFrameMillis { frameMillis ->
                    if (previousMillis >= 0L) {
                        val elapsedMillis = frameMillis - previousMillis
                        phases.forEachIndexed { index, phase ->
                            phase.floatValue = advanceBarPhase(
                                phase = phase.floatValue,
                                elapsedMillis = elapsedMillis,
                                periodMillis = BAR_PERIODS_MILLIS[index],
                            )
                        }
                    }
                    previousMillis = frameMillis
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        // 프레임마다 바뀌는 값은 여기서만 읽는다. 바깥에서 읽으면 행 전체가 매 프레임 다시 그려진다.
        drawNowPlayingBars(phases.map { barLevelAt(it.floatValue) }, color, glow.value)
    }
}

/**
 * [elapsedMillis] 만큼 흐른 뒤의 위상. 한 주기를 넘은 만큼만 남겨 아무리 돌려도 값이 자라지
 * 않는다 — 그래서 기둥이 한쪽으로 흐르지 않는다.
 */
internal fun advanceBarPhase(phase: Float, elapsedMillis: Long, periodMillis: Int): Float {
    // 한 주기가 오르내림 한 번이라 올라가는 데 걸리는 시간의 두 배다.
    val cycleMillis = periodMillis * 2f
    return (phase + (elapsedMillis / cycleMillis)).mod(1f)
}

/** 위상에서의 기둥 높이. 위상 0 에서 가장 낮고 0.5 에서 꽉 찬다. */
internal fun barLevelAt(phase: Float): Float {
    val rising = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
    return MIN_LEVEL + ((1f - MIN_LEVEL) * FastOutSlowInEasing.transform(rising))
}

private fun DrawScope.drawNowPlayingBars(levels: List<Float>, color: Color, glow: Float) {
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
