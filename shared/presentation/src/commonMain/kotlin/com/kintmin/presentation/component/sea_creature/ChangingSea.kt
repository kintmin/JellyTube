package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.Sea
import com.kintmin.domain.ear_training.model.SeaCreature
import com.kintmin.domain.ear_training.rule.MeetingTimeline
import com.kintmin.presentation.animation.MovingCanvas
import com.kintmin.presentation.component.sea_creature.drawing.SeaPen
import com.kintmin.presentation.component.sea_creature.drawing.lightAndDrifts
import com.kintmin.presentation.component.sea_creature.drawing.ring
import com.kintmin.presentation.component.sea_creature.drawing.water
import kotlin.math.hypot

private const val SPREAD_SECONDS = 1.1f

/** 바다까지 바뀌면 새 바다가 몸이 있는 데서부터 번져 나온다. */
@Composable
internal fun ChangingSea(timeline: MeetingTimeline, seconds: State<Float>, contentPadding: PaddingValues) {
    val seaAt = timeline.seaAt ?: return MovingWater(timeline.met.sea)
    val isOpened by remember(timeline) { derivedStateOf { seconds.value >= seaAt } }
    val isCovered by remember(timeline) { derivedStateOf { seconds.value >= seaAt + SPREAD_SECONDS } }
    val circle = remember { Path() }
    if (!isCovered) MovingWater(timeline.previous.sea)
    if (!isOpened) return
    MovingWater(
        sea = timeline.met.sea,
        modifier = Modifier.drawWithContent {
            val spread = smoothstep((seconds.value - seaAt) / SPREAD_SECONDS)
            val center = centerIn(contentPadding)
            val radius = hypot(size.width, size.height) * spread
            circle.rewind()
            circle.addOval(Rect(center, radius))
            clipPath(circle) { this@drawWithContent.drawContent() }
            SeaPen(this, circle).ring(center, radius, width = 2.dp.toPx(), alpha = .5f * (1 - spread))
        },
    )
}

private fun DrawScope.centerIn(padding: PaddingValues): Offset {
    val left = padding.calculateLeftPadding(layoutDirection).toPx()
    val right = size.width - padding.calculateRightPadding(layoutDirection).toPx()
    val top = padding.calculateTopPadding().toPx()
    val bottom = size.height - padding.calculateBottomPadding().toPx()
    return Offset((left + right) / 2, (top + bottom) / 2)
}

@Composable
private fun MovingWater(sea: Sea, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    MovingCanvas(modifier = modifier.fillMaxSize()) { swimming ->
        val pen = SeaPen(this, path)
        pen.water(sea)
        pen.lightAndDrifts(sea, swimming)
    }
}

@Preview
@Composable
private fun ChangingSeaPreview() {
    JellyTubeTheme {
        Box(Modifier.size(width = 360.dp, height = 480.dp)) {
            ChangingSea(
                timeline = remember { MeetingTimeline(SeaCreature.SPINY_LOBSTER) },
                seconds = remember { mutableFloatStateOf(5.2f) },
                contentPadding = PaddingValues(),
            )
        }
    }
}

@Preview
@Composable
private fun MovingWaterPreview() {
    JellyTubeTheme { MovingWater(modifier = Modifier.size(200.dp), sea = Sea.OPEN) }
}
