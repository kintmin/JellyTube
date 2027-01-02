package com.kintmin.presentation.component.sea_creature

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.airBubble
import com.kintmin.presentation.component.sea_creature.drawing.bodyLight
import com.kintmin.presentation.component.sea_creature.drawing.creature
import com.kintmin.presentation.component.sea_creature.drawing.halo
import com.kintmin.presentation.component.sea_creature.drawing.lightAndDrifts
import com.kintmin.presentation.component.sea_creature.drawing.lit
import com.kintmin.presentation.component.sea_creature.drawing.ring
import com.kintmin.presentation.component.sea_creature.drawing.water
import kotlin.math.PI
import kotlin.math.sin

/** 방울이 바닥에서 생물에게 닿기까지. */
private const val FLIGHT_SECONDS = .42f
private const val LIT_SECONDS = .45f
private const val HALO_SECONDS = .7f

/** 맞힌 만큼의 방울을 하나씩 삼키며 자라는 생물. [seconds] 는 [timeline] 을 시작한 뒤로 흐른 시간이다. */
@Composable
fun GrowingCreatureTank(
    timeline: GrowthTimeline,
    seconds: State<Float>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    hasWater: Boolean = true,
) {
    val path = remember { Path() }
    val light = remember { bodyLight() }
    val creature = timeline.growth.creature
    val isSettled by remember(timeline) { derivedStateOf { seconds.value >= timeline.settledAt } }
    Box(modifier = modifier.clipToBounds()) {
        MovingCanvas(modifier = Modifier.fillMaxSize()) { swimming ->
            // 시간을 지켜보면 화면이 바뀔 때마다 생물을 다시 그린다. 움직이지 않을 때도 끝난 모습은 그려야 해 끝난 것만 지켜본다.
            val played = if (isSettled) timeline.settledAt else Snapshot.withoutReadObservation { seconds.value }
            val pen = SeaPen(this, path)
            if (hasWater) pen.water(creature.sea)
            pen.lightAndDrifts(creature.sea, swimming)
            inset(contentPadding) {
                val bodyScale = timeline.growthAt(played).tankScale * timeline.swellAt(played)
                val glowing = played - timeline.glowAt
                if (glowing in 0f..HALO_SECONDS) pen.halo(center, size.minDimension * .55f, alpha = .5f * (1 - glowing / HALO_SECONDS))
                scale(bodyScale) { pen.creature(creature, swimming) }
                if (glowing > 0) {
                    pen.lit(light, alpha = .6f * (1 - glowing / LIT_SECONDS)) { scale(bodyScale) { pen.creature(creature, swimming) } }
                }
            }
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            inset(contentPadding) {
                val pen = SeaPen(this, path)
                pen.waitingBubbles(timeline, seconds.value)
                pen.spreadingRing((seconds.value - timeline.glowAt) / HALO_SECONDS)
            }
        }
    }
}

private inline fun DrawScope.inset(padding: PaddingValues, draw: DrawScope.() -> Unit) = inset(
    left = padding.calculateLeftPadding(layoutDirection).toPx(),
    top = padding.calculateTopPadding().toPx(),
    right = padding.calculateRightPadding(layoutDirection).toPx(),
    bottom = padding.calculateBottomPadding().toPx(),
    block = draw,
)

/** 다 삼킨 몸에서 한 번 퍼지는 고리. */
private fun SeaPen.spreadingRing(progress: Float) {
    if (progress <= 0 || progress >= 1) return
    val left = 1 - progress
    val radius = scope.size.minDimension * lerp(.18f, .72f, 1 - left * left * left)
    ring(scope.center, radius, width = with(scope) { 2.dp.toPx() }, alpha = .7f * left * left)
}

/** 아직 들어가지 않은 방울. 바닥에 모여 있다가 하나씩 오른다. */
private fun SeaPen.waitingBubbles(timeline: GrowthTimeline, played: Float) {
    val unit = with(scope) { 1.dp.toPx() }
    val (width, height) = scope.size
    val fullRadius = (4.5f + timeline.growth.creature.sea.ordinal * 1.5f) * unit
    timeline.gulps.forEachIndexed { index, gulpAt ->
        if (played >= gulpAt) return@forEachIndexed
        val place = if (timeline.gulps.size == 1) .5f else index / timeline.gulps.lastIndex.toFloat()
        val start = Offset(width * lerp(.16f, .84f, place), height - 10 * unit + sin(played * 3 + index) * 2 * unit)
        val flown = FastOutSlowInEasing.transform((1 - (gulpAt - played) / FLIGHT_SECONDS).coerceIn(0f, 1f))
        val side = if (start.x < scope.center.x) -1 else 1
        val at = start + (scope.center - start) * flown + Offset(side * sin(flown * PI.toFloat()) * 14 * unit, 0f)
        val born = ((played - index * .02f) / .2f).coerceIn(0f, 1f)
        airBubble(at, radius = fullRadius * born * lerp(1f, .6f, flown * flown))
    }
}

@Preview
@Composable
private fun GrowingCreatureTankPreview() {
    val previous = SeaCreatureGrowth(lengthMillimeters = 231)
    val timeline = GrowthTimeline.of(previous, previous.grownBy(12), hitCount = 12) ?: return
    JellyTubeTheme {
        GrowingCreatureTank(
            timeline = timeline,
            seconds = remember { mutableFloatStateOf(.9f) },
            modifier = Modifier.width(360.dp).aspectRatio(2f),
        )
    }
}
