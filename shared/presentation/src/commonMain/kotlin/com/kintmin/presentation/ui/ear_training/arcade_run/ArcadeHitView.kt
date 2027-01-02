package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.rule.ARCADE_HIT_MILLIMETERS
import com.kintmin.domain.ear_training.rule.HIT_BUBBLE_SECONDS
import com.kintmin.presentation.component.sea_creature.RisingGrownPill
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.airBubble
import com.kintmin.presentation.component.sea_creature.drawing.ring
import com.kintmin.presentation.component.sea_creature.ringing
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val RING_SECONDS = .5f

/** 자란 만큼이 떠올라 사라지기까지. 다음 문제가 시작된 뒤에도 남아, 기다리게 하지 않고 읽을 틈을 준다. */
private const val RISING_SECONDS = 1.1f
private const val HIT_SECONDS = HIT_BUBBLE_SECONDS + RISING_SECONDS

/** 이 판에서 마지막으로 맞힌 뒤로 흐른 시간(초). 방울이 닿는 때에 기기를 짧게 울린다. */
@Composable
internal fun rememberSecondsSinceHit(hitCount: Int): State<Float> {
    val haptic = LocalHapticFeedback.current
    val hitsBefore = remember { hitCount }
    val seconds = remember { Animatable(HIT_SECONDS) }
    LaunchedEffect(hitCount) {
        if (hitCount == hitsBefore) return@LaunchedEffect
        launch {
            delay(HIT_BUBBLE_SECONDS.toDouble().seconds)
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        }
        seconds.snapTo(0f)
        seconds.animateTo(HIT_SECONDS, tween(durationMillis = (HIT_SECONDS * 1000).toInt(), easing = LinearEasing))
    }
    return seconds.asState()
}

/** 방울을 삼키며 부푸는 몸의 배율. */
internal fun hitSwellAt(seconds: Float): Float = 1f + ringing(seconds - HIT_BUBBLE_SECONDS, height = .16, fade = 3f, sway = 14f).toFloat()

/** 맞힌 답이 방울이 되어 가운데의 생물에게 들어가고 자란 만큼이 떠오른다. [from] 은 누른 답의 자리이고, 이 그림의 너비와 높이에 대한 비율이다. */
@Composable
internal fun ArcadeHitView(seconds: State<Float>, sea: Sea, from: Offset, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val flown = seconds.value / HIT_BUBBLE_SECONDS
            if (flown < 1) {
                val eased = FastOutSlowInEasing.transform(flown)
                val start = Offset(size.width * from.x, size.height * from.y)
                val radius = (9 + sea.ordinal * 3).dp.toPx() * lerp(1f, .55f, eased * eased)
                SeaPen(this, path).airBubble(at = start + (center - start) * eased, radius = radius)
                return@Canvas
            }
            val spread = (seconds.value - HIT_BUBBLE_SECONDS) / RING_SECONDS
            if (spread < 1) {
                val radius = size.minDimension * lerp(.28f, .5f, spread)
                SeaPen(this, path).ring(center, radius, width = 2.5.dp.toPx(), alpha = .6f * (1 - spread))
            }
        }
        RisingGrownPill(
            modifier = Modifier.offset(x = minOf(maxWidth, maxHeight) * .34f, y = -minOf(maxWidth, maxHeight) * .2f),
            millimeters = ARCADE_HIT_MILLIMETERS,
            progress = { (seconds.value - HIT_BUBBLE_SECONDS) / RISING_SECONDS },
        )
    }
}

@Preview
@Composable
private fun ArcadeHitViewPreview() {
    JellyTubeTheme {
        ArcadeHitView(
            modifier = Modifier.size(240.dp),
            seconds = remember { mutableFloatStateOf(.16f) },
            sea = Sea.COAST,
            from = Offset(.25f, 1f),
        )
    }
}
