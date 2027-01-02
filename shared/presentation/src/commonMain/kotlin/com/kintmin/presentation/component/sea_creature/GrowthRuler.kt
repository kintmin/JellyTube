package com.kintmin.presentation.component.sea_creature

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.GrowthTimeline
import com.kintmin.domain.ear_training.rule.waypoints
import com.kintmin.presentation.extension.lengthText
import kotlin.math.ceil
import kotlin.math.floor

private val SCALE_HEIGHT = 26.dp

/** 몇 m 로 자랐든 1mm 가 늘 이만큼이라, 같은 만큼 맞히면 같은 만큼 미끄러진다. */
private val MILLIMETER = 4.dp

/** 바늘의 자리. 앞으로 갈 길이 더 길게 보이게 가운데보다 왼쪽에 둔다. */
private const val NEEDLE_RATIO = .42f

private val LABEL_GAP = 6.dp
private const val GROWN_ALPHA = .34f

/** 이번에 자란 만큼 눈금이 바늘 밑으로 밀리는 줄자. 생물을 만나는 자리와 사이의 표지에는 깃발이 서 있다. */
@Composable
internal fun GrowthRuler(timeline: GrowthTimeline, seconds: State<Float>, modifier: Modifier = Modifier) {
    val colors = JellyTubeTheme.colors
    val accent = MaterialTheme.colorScheme.tertiary
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.overlayContentSecondary)
    val density = LocalDensity.current
    val labelHeight = with(density) { labelStyle.lineHeight.toDp() }
    val textMeasurer = rememberTextMeasurer(cacheSize = 16)
    val flagPath = remember { Path() }
    val flags = remember(timeline) {
        val creatures = listOfNotNull(timeline.growth.creature, timeline.growth.next)
        creatures.map { it.metAtMillimeters } + timeline.growth.waypoints.map { it.millimeters }
    }
    // 길거나 글자를 키워 서로 닿으면 하나씩 거른다.
    val labelStep = remember(timeline, labelStyle, density) {
        val shown = timeline.previous.lengthMillimeters / 10 * 10..timeline.growth.lengthMillimeters + 100 step 10
        val widest = shown.maxOf { textMeasurer.measure(lengthText(it), labelStyle).size.width }
        if (widest + with(density) { LABEL_GAP.toPx() } <= with(density) { MILLIMETER.toPx() } * 10) 10 else 20
    }
    Canvas(modifier = modifier.fillMaxWidth().height(SCALE_HEIGHT + labelHeight).clipToBounds()) {
        val length = timeline.lengthAt(seconds.value)
        val needle = size.width * NEEDLE_RATIO
        val unit = MILLIMETER.toPx()
        val scaleHeight = SCALE_HEIGHT.toPx()
        fun xOf(millimeters: Float) = needle + (millimeters - length) * unit

        val grownFrom = xOf(timeline.previous.lengthMillimeters.toFloat()).coerceAtLeast(0f)
        drawRect(accent, Offset(grownFrom, 0f), Size(needle - grownFrom, scaleHeight), alpha = GROWN_ALPHA)
        val first = floor(length - needle / unit).toInt().coerceAtLeast(0)
        val last = ceil(length + (size.width - needle) / unit).toInt()
        for (millimeters in first..last) {
            val x = xOf(millimeters.toFloat())
            val (color, height) = when {
                millimeters % 10 == 0 -> colors.overlayContent to 22.dp
                millimeters % 5 == 0 -> colors.overlayContentMuted to 15.dp
                else -> colors.overlayContentFaint to 9.dp
            }
            drawLine(color, Offset(x, 0f), Offset(x, height.toPx()), strokeWidth = 1.dp.toPx())
            if (millimeters % labelStep == 0) label(textMeasurer, lengthText(millimeters), labelStyle, x, scaleHeight)
        }
        flags.forEach { flag(flagPath, xOf(it.toFloat()), scaleHeight, colors.accentLight) }
        drawRect(colors.overlayContent, Offset(needle - 1.dp.toPx(), 0f), Size(2.5.dp.toPx(), scaleHeight))
    }
}

/** 끝에서 잘리는 글은 적지 않는다. */
private fun DrawScope.label(textMeasurer: TextMeasurer, text: String, style: TextStyle, x: Float, top: Float) {
    val layout = textMeasurer.measure(text, style)
    val left = x - layout.size.width / 2
    if (left >= 0 && left + layout.size.width <= size.width) drawText(layout, topLeft = Offset(left, top))
}

private fun DrawScope.flag(path: Path, x: Float, height: Float, color: Color) {
    val unit = 1.dp.toPx()
    drawRect(color, Offset(x - unit, 0f), Size(2.5f * unit, height))
    path.rewind()
    path.moveTo(x, 0f)
    path.lineTo(x + 15 * unit, 6 * unit)
    path.lineTo(x, 12 * unit)
    path.close()
    drawPath(path, color)
}

@Preview
@Composable
private fun GrowthRulerPreview() {
    val previous = SeaCreatureGrowth(lengthMillimeters = 231)
    val timeline = GrowthTimeline.of(previous, previous.grownBy(12), hitCount = 12) ?: return
    JellyTubeTheme { GrowthRuler(timeline = timeline, seconds = remember { mutableFloatStateOf(1.2f) }) }
}
