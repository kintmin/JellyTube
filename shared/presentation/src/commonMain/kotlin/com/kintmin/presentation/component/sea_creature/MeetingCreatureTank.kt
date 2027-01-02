package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.rule.MeetingTimeline
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.sea_creature.drawing.RisingBubbles
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.bodyLight
import com.kintmin.presentation.component.sea_creature.drawing.creature
import com.kintmin.presentation.component.sea_creature.drawing.darken
import com.kintmin.presentation.component.sea_creature.drawing.flash
import com.kintmin.presentation.component.sea_creature.drawing.halo
import com.kintmin.presentation.component.sea_creature.drawing.lit
import com.kintmin.presentation.component.sea_creature.drawing.ring
import kotlin.math.exp

/** 몸이 놓이는 자리의 높이에 대한 너비. */
private const val BODY_RATIO = 1 / .7f

/** 더 크면 박마다 깜박이는 몸이 1초에 세 번 넘게 번쩍이는 것이 된다(WCAG 2.3.1). 넓은 화면에서도 폰에서 잰 크기를 넘지 않게 한다. */
private val BODY_MAX_WIDTH = 300.dp

/** 나타날 때 퍼지는 고리. 앞 고리보다 늦는 시간(초)이다. */
private val RINGS = listOf(0f, .14f, .3f)
private const val RING_SECONDS = .9f

/** 더 짙으면 고리 셋이 훑는 넓이가 1초에 세 번 넘게 번쩍이는 것이 된다(WCAG 2.3.1). */
private const val RING_ALPHA = .36f
private const val BURST_PLACES = 9

/** [timeline] 대로 한 생물이 다음 생물로 바뀌는 바다. 몸은 [contentPadding] 안의 가운데에 놓인다. [seconds] 는 시작한 뒤로 흐른 시간이다. */
@Composable
fun MeetingCreatureTank(
    timeline: MeetingTimeline,
    seconds: State<Float>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val path = remember { Path() }
    Box(modifier = modifier.clipToBounds()) {
        ChangingSea(timeline = timeline, seconds = seconds, contentPadding = contentPadding)
        Canvas(modifier = Modifier.fillMaxSize()) { SeaPen(this, path).darken(timeline.darknessAt(seconds.value)) }
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            val bodyModifier = Modifier.widthIn(max = BODY_MAX_WIDTH).aspectRatio(BODY_RATIO)
            Canvas(modifier = bodyModifier) { SeaPen(this, path).lightBehindBody(timeline, seconds.value) }
            ChangingBody(modifier = bodyModifier, timeline = timeline, seconds = seconds)
            BurstBubbles(modifier = bodyModifier, timeline = timeline, seconds = seconds)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val since = seconds.value - timeline.burstAt
            if (since >= 0) SeaPen(this, path).flash(.78f * exp(-6 * since))
        }
    }
}

private fun SeaPen.lightBehindBody(timeline: MeetingTimeline, played: Float) {
    val (center, width) = scope.center to scope.size.width
    val (haloRadius, haloAlpha) = timeline.haloAt(played)
    halo(center, width * haloRadius, haloAlpha)
    for (late in RINGS) {
        val progress = (played - timeline.burstAt - late) / RING_SECONDS
        if (progress <= 0 || progress >= 1) continue
        val left = 1 - progress
        val lineWidth = with(scope) { lerp(.5f, 3.5f, left).dp.toPx() }
        ring(center, width * (.2f + .75f * slowing(progress)), width = lineWidth, alpha = RING_ALPHA * left * left)
    }
}

@Composable
private fun ChangingBody(timeline: MeetingTimeline, seconds: State<Float>, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    val light = remember { bodyLight() }
    val isSettled by remember(timeline) { derivedStateOf { seconds.value >= timeline.endAt } }
    MovingCanvas(
        modifier = modifier.graphicsLayer {
            scaleX = timeline.bodyScaleAt(seconds.value)
            scaleY = scaleX
        },
    ) { swimming ->
        // 시간을 지켜보면 화면이 바뀔 때마다 생물을 다시 그린다. 움직이지 않을 때도 끝난 모습은 그려야 해 끝난 것만 지켜본다.
        val played = if (isSettled) timeline.endAt else Snapshot.withoutReadObservation { seconds.value }
        val pen = SeaPen(this, path)
        val whiteness = timeline.whitenessAt(played)
        if (whiteness < 1) pen.creature(if (played < timeline.burstAt) timeline.previous else timeline.met, swimming)
        pen.lit(light, whiteness) { pen.creature(timeline.silhouetteAt(played), swimming) }
    }
}

/** 나타나는 순간 몸의 둘레에서 한꺼번에 올라오는 방울. */
@Composable
private fun BurstBubbles(timeline: MeetingTimeline, seconds: State<Float>, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    val bubbles = remember { RisingBubbles() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val hasBurst by remember(timeline) { derivedStateOf { seconds.value in timeline.burstAt..<timeline.endAt } }
    LaunchedEffect(hasBurst) {
        if (!hasBurst) return@LaunchedEffect
        repeat(BURST_PLACES) { index ->
            val x = .5f + (index - BURST_PLACES / 2) * .11f
            val y = .6f + .03f * (index * 37 % 10)
            bubbles.blow(from = Offset(size.width * x, size.height * y), count = 7)
        }
    }
    MovingCanvas(modifier = modifier.onSizeChanged { size = it }) { bubbles.draw(SeaPen(this, path)) }
}

@Preview
@Composable
private fun MeetingCreatureTankPreview() {
    JellyTubeTheme {
        MeetingCreatureTank(
            modifier = Modifier.size(width = 360.dp, height = 480.dp),
            timeline = remember { MeetingTimeline(SeaCreature.SPINY_LOBSTER) },
            seconds = remember { mutableFloatStateOf(3.6f) },
        )
    }
}

@Preview
@Composable
private fun ChangingBodyPreview() {
    JellyTubeTheme {
        ChangingBody(
            modifier = Modifier.size(width = 300.dp, height = 210.dp),
            timeline = remember { MeetingTimeline(SeaCreature.ORCA) },
            seconds = remember { mutableFloatStateOf(2f) },
        )
    }
}

@Preview
@Composable
private fun BurstBubblesPreview() {
    JellyTubeTheme {
        BurstBubbles(
            modifier = Modifier.size(width = 300.dp, height = 210.dp),
            timeline = remember { MeetingTimeline(SeaCreature.ORCA) },
            seconds = remember { mutableFloatStateOf(3.3f) },
        )
    }
}
