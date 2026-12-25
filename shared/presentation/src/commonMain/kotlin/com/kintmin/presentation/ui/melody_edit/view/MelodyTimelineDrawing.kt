package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.theme.color.JellyTubeColors
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.ui.karaoke_pitch.NOTE_SELECTION_FILL_ALPHA
import com.kintmin.presentation.ui.melody_edit.GHOST_NOTE_ALPHA
import com.kintmin.presentation.ui.melody_edit.MelodySelectionBox

/** 이보다 촘촘하면 선이 면처럼 보여 그리지 않는다. */
private val MIN_LINE_GAP = 8.dp

/** 마디, 박, [gridTick] 순으로 흐려지는 세로선. */
internal fun DrawScope.drawGridLines(
    viewport: TimelineViewportState,
    score: MelodyScore,
    gridTick: Int,
    colors: JellyTubeColors,
) {
    val step = listOf(gridTick, MelodyNote.TICKS_PER_BEAT, score.ticksPerBar)
        .firstOrNull { score.msOf(it) / viewport.msPerPx >= MIN_LINE_GAP.toPx() }
        ?: return
    val endTick = score.tickAt(viewport.visibleEndMs.toLong())
    var tick = score.gridCellAt(score.tickAt(viewport.visibleStartMs.toLong()), step).first
    while (tick <= endTick) {
        val x = viewport.xOf(score.msOf(tick))
        val tickInBar = tick % score.ticksPerBar
        val color = when {
            tickInBar == 0 -> colors.contentFaint
            tickInBar % MelodyNote.TICKS_PER_BEAT == 0 -> colors.outlineSubtle
            else -> colors.subtleFill
        }
        drawLine(color, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        tick = score.gridCellAt(tick, step).last + 1
    }
}

/** 다른 레이어의 음표. 잡히지 않으므로 고치는 음표와 헷갈리지 않게 색을 뺀다. */
internal fun DrawScope.drawGhostNotes(
    layers: List<MelodyNoteLayer>,
    viewport: TimelineViewportState,
    rowsState: MelodyRollRowsState,
    score: MelodyScore,
    colors: JellyTubeColors,
) {
    val color = colors.contentFaint.copy(alpha = GHOST_NOTE_ALPHA)
    val inset = 2.dp.toPx()
    val corner = CornerRadius(4.dp.toPx())
    layers.forEach { layer ->
        layer.notes.forEach { note ->
            val left = viewport.xOf(score.msOf(note.startTick))
            val right = viewport.xOf(score.msOf(note.endTick))
            val top = rowsState.topOf(rowsState.rowOf(note.midi)) + inset
            val barSize = Size((right - left - 1.dp.toPx()).coerceAtLeast(2f), rowsState.rowHeightPx - inset * 2)
            if (right < 0 || left > size.width || top > size.height || top + barSize.height < 0) return@forEach
            drawRoundRect(color, Offset(left, top), barSize, corner)
        }
    }
}

/** 고르기 사각형. 줄 단위로 그려 어느 높이까지 걸리는지 보이게 한다. */
internal fun DrawScope.drawSelectionBox(
    box: MelodySelectionBox,
    viewport: TimelineViewportState,
    rowsState: MelodyRollRowsState,
    score: MelodyScore,
    colors: JellyTubeColors,
) {
    val topLeft = Offset(viewport.xOf(score.msOf(minOf(box.fromTick, box.toTick))), rowsState.topOf(minOf(box.fromRow, box.toRow)))
    val bottomRight = Offset(
        viewport.xOf(score.msOf(maxOf(box.fromTick, box.toTick))),
        rowsState.topOf(maxOf(box.fromRow, box.toRow) + 1),
    )
    val boxSize = Size(bottomRight.x - topLeft.x, bottomRight.y - topLeft.y)
    drawRect(colors.accentContent.copy(alpha = NOTE_SELECTION_FILL_ALPHA), topLeft, boxSize)
    drawRect(colors.accentContent, topLeft, boxSize, style = Stroke(width = 1.dp.toPx()))
}

internal fun DrawScope.drawPlayhead(viewport: TimelineViewportState, positionMs: Long, colors: JellyTubeColors) {
    val width = 2.dp.toPx()
    val x = viewport.xOf(positionMs) - width / 2
    if (x < -width || x > size.width) return
    drawRect(color = colors.accentMid, topLeft = Offset(x.coerceAtLeast(0f), 0f), size = Size(width, size.height))
}
