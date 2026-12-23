package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.color.JellyTubeColors
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.gesture.timeline.TimelineViewportState

/** 이보다 촘촘하면 선이 면처럼 보여 그리지 않는다. */
private val MIN_LINE_GAP = 8.dp

/** 마디, 박, [gridTick] 순으로 흐려지는 세로선. */
internal fun DrawScope.drawGridLines(
    viewport: TimelineViewportState,
    score: MelodyScore,
    gridTick: Int,
    colors: JellyTubeColors,
) {
    val step = listOf(gridTick, MelodyNote.TICKS_PER_BEAT, MelodyScore.TICKS_PER_BAR)
        .firstOrNull { score.msOf(it) / viewport.msPerPx >= MIN_LINE_GAP.toPx() }
        ?: return
    val endTick = score.tickAt(viewport.visibleEndMs.toLong())
    var tick = score.tickAt(viewport.visibleStartMs.toLong()) / step * step
    while (tick <= endTick) {
        val x = viewport.xOf(score.msOf(tick))
        val color = when {
            tick % MelodyScore.TICKS_PER_BAR == 0 -> colors.contentFaint
            tick % MelodyNote.TICKS_PER_BEAT == 0 -> colors.outlineSubtle
            else -> colors.subtleFill
        }
        drawLine(color, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        tick += step
    }
}

internal fun DrawScope.drawPlayhead(viewport: TimelineViewportState, positionMs: Long, colors: JellyTubeColors) {
    val width = 2.dp.toPx()
    val x = viewport.xOf(positionMs) - width / 2
    if (x < -width || x > size.width) return
    drawRect(color = colors.accentMid, topLeft = Offset(x.coerceAtLeast(0f), 0f), size = Size(width, size.height))
}
