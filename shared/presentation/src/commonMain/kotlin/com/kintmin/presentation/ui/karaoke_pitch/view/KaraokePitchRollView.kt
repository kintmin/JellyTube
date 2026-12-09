package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.accentContent
import com.kintmin.presentation.theme.accentDeep
import com.kintmin.presentation.theme.accentLight
import com.kintmin.presentation.theme.accentMid
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.theme.outlineSubtle
import com.kintmin.presentation.theme.subtleFill
import com.kintmin.presentation.ui.custom_ui.timeline.TimelineViewportState
import com.kintmin.presentation.ui.custom_ui.timeline.rememberTimelineViewportState

/** 보이는 음표의 최저·최고음 위아래로 남기는 반음 수. */
private const val PITCH_PADDING = 2

/** 음이 한두 개뿐이어도 막대가 화면을 다 덮지 않게 세로로 최소 이만큼 보여 준다. */
private const val MIN_VISIBLE_SEMITONES = 12

private val BLACK_KEYS = setOf(1, 3, 6, 8, 10)

/**
 * 음표를 시간(가로)과 음 높이(세로)로 펼친다. 세로 범위는 보이는 구간의 음표에 맞춰 부드럽게 옮긴다.
 * 재생선에 닿은 음표는 색과 함께 두께도 바꿔, 색을 구분하지 못해도 지금 음을 알 수 있게 한다.
 *
 * [gestures] 는 처음 한 번만 붙는다. 바뀌는 값은 그 안에서 람다로 읽는다.
 * [isRangeFrozen] 이면 세로 범위를 옮기지 않는다 — 끄는 중에 음표가 손가락 밑에서 튀지 않게 한다.
 */
@Composable
fun KaraokePitchRollView(
    modifier: Modifier,
    viewport: TimelineViewportState,
    notes: List<PitchNote>,
    positionMs: State<Long>,
    gestures: suspend PointerInputScope.(axis: () -> PitchRollAxis) -> Unit,
    selectedIndices: Set<Int> = emptySet(),
    grabbedEdge: PitchNoteSheet.Edge? = null,
    selectionBox: SelectionRect? = null,
    isRangeFrozen: Boolean = false,
) {
    val selectedIndex = selectedIndices.singleOrNull()
    val currentGestures by rememberUpdatedState(gestures)
    val lastRange = remember { mutableStateOf(57f to 72f) }
    val targetRange = if (isRangeFrozen) {
        lastRange.value
    } else {
        visiblePitchRange(notes, viewport.visibleStartMs, viewport.visibleEndMs)
    }
    SideEffect { lastRange.value = targetRange }
    val low by animateFloatAsState(targetRange.first, label = "pitchRangeLow")
    val high by animateFloatAsState(targetRange.second, label = "pitchRangeHigh")
    var heightPx by remember { mutableFloatStateOf(0f) }
    val axis = { PitchRollAxis(low = low, high = high, heightPx = heightPx) }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 10.sp, color = contentMuted)
    val surface = MaterialTheme.colorScheme.surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged {
                viewport.updateWidth(it.width.toFloat())
                heightPx = it.height.toFloat()
            }
            .pointerInput(viewport) { currentGestures(this, axis) },
    ) {
        val rollAxis = axis()
        val rowHeight = rollAxis.rowHeight
        fun yOf(midi: Int): Float = rollAxis.yOf(midi)

        drawRect(color = surface)
        for (midi in low.toInt() - 1..high.toInt() + 1) {
            val top = yOf(midi)
            if (midi.mod(12) in BLACK_KEYS) {
                drawRect(color = subtleFill, topLeft = Offset(0f, top), size = Size(size.width, rowHeight))
            }
            if (midi.mod(12) == 0) {
                drawLine(outlineSubtle, Offset(0f, top + rowHeight), Offset(size.width, top + rowHeight), 1.dp.toPx())
                drawText(textMeasurer, "C${midi / 12 - 1}", Offset(4.dp.toPx(), top), labelStyle)
            }
        }

        val now = positionMs.value
        val corner = CornerRadius(rowHeight / 2)
        notes.forEachIndexed { index, note ->
            val left = viewport.xOf(note.startMs)
            val right = viewport.xOf(note.endMs)
            if (right < 0f || left > size.width) return@forEachIndexed
            val isActive = now in note.startMs until note.endMs
            val isSelected = index in selectedIndices
            val inset = if (isActive || isSelected) 0f else rowHeight * 0.15f
            val topLeft = Offset(left, yOf(note.midi) + inset)
            val barSize = Size((right - left).coerceAtLeast(2f), rowHeight - inset * 2)
            val isPast = note.endMs <= now
            drawRoundRect(
                color = if (isActive) accentLight else accentDeep.copy(alpha = if (isPast) 0.5f else 1f),
                topLeft = topLeft,
                size = barSize,
                cornerRadius = corner,
            )
            if (isActive || isSelected) {
                val strokeWidth = if (isSelected) 3.dp.toPx() else 2.dp.toPx()
                drawRoundRect(accentContent, topLeft, barSize, corner, style = Stroke(width = strokeWidth))
            }
            if (index == selectedIndex) drawNoteHandles(left, right, yOf(note.midi), rowHeight)
        }

        val grabbedNote = selectedIndex?.let { notes.getOrNull(it) }
        if (grabbedNote != null && grabbedEdge != null) {
            val edgeMs = if (grabbedEdge == PitchNoteSheet.Edge.Start) grabbedNote.startMs else grabbedNote.endMs
            drawRect(
                color = accentContent,
                topLeft = Offset(viewport.xOf(edgeMs) - 1.dp.toPx(), 0f),
                size = Size(2.dp.toPx(), size.height),
            )
        }

        selectionBox?.let { box ->
            val topLeft = Offset(
                viewport.xOf(minOf(box.fromMs, box.toMs)),
                yOf(maxOf(box.fromMidi, box.toMidi)),
            )
            val boxSize = Size(
                viewport.xOf(maxOf(box.fromMs, box.toMs)) - topLeft.x,
                yOf(minOf(box.fromMidi, box.toMidi)) + rowHeight - topLeft.y,
            )
            drawRect(accentContent.copy(alpha = 0.15f), topLeft, boxSize)
            drawRect(accentContent, topLeft, boxSize, style = Stroke(width = 1.dp.toPx()))
        }

        drawPlayhead(viewport.xOf(now))
    }
}

/** 고르기 사각형. 행 단위로 그려 어느 높이까지 걸리는지 보이게 한다. */
data class SelectionRect(val fromMs: Long, val toMs: Long, val fromMidi: Int, val toMidi: Int)

/** 고른 음표 양 끝의 손잡이. 막대보다 위아래로 삐져나와, 막대가 얇아도 잡을 곳이 보인다. */
private fun DrawScope.drawNoteHandles(left: Float, right: Float, rowTop: Float, rowHeight: Float) {
    val width = 6.dp.toPx()
    val overhang = 6.dp.toPx()
    val handleSize = Size(width, rowHeight + overhang * 2)
    val corner = CornerRadius(width / 2)
    listOf(left, right).forEach { x ->
        drawRoundRect(
            color = accentContent,
            topLeft = Offset(x - width / 2, rowTop - overhang),
            size = handleSize,
            cornerRadius = corner,
        )
    }
}

private fun DrawScope.drawPlayhead(x: Float) {
    val halfWidth = 1.dp.toPx()
    // 0초와 끝에서 선의 절반이 화면 밖으로 잘리지 않게 안쪽으로 붙인다.
    val left = (x - halfWidth).coerceIn(0f, size.width - halfWidth * 2)
    drawRect(
        color = accentMid,
        topLeft = Offset(left, 0f),
        size = Size(2.dp.toPx(), size.height),
    )
}

/** 보이는 구간 음표의 세로 범위. 보이는 음표가 없으면 곡 전체로 잡는다. */
private fun visiblePitchRange(notes: List<PitchNote>, startMs: Float, endMs: Float): Pair<Float, Float> {
    val visible = notes.filter { it.endMs > startMs && it.startMs < endMs }.ifEmpty { notes }
    if (visible.isEmpty()) return 57f to 72f
    var low = visible.minOf { it.midi } - PITCH_PADDING
    var high = visible.maxOf { it.midi } + PITCH_PADDING
    val shortBy = MIN_VISIBLE_SEMITONES - (high - low)
    if (shortBy > 0) {
        low -= shortBy / 2
        high += shortBy - shortBy / 2
    }
    return low.toFloat() to high.toFloat()
}

@Preview
@Composable
private fun KaraokePitchRollViewPreview() {
    JellyTubeTheme {
        val viewport = rememberTimelineViewportState(initialVisibleMs = 8_000, maxVisibleRatio = 1f)
            .apply { updateContent(240_000) }
        KaraokePitchRollView(
            modifier = Modifier.height(240.dp),
            viewport = viewport,
            notes = listOf(
                PitchNote(1_000, 1_600, 64),
                PitchNote(1_700, 2_200, 67),
                PitchNote(2_300, 3_400, 69),
                PitchNote(3_600, 4_000, 67),
                PitchNote(4_100, 5_200, 64),
            ),
            positionMs = remember { mutableLongStateOf(2_500) },
            gestures = {},
            selectedIndices = setOf(2),
        )
    }
}
