package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.presentation.designsystem.theme.ChartLabelStyle
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.color.JellyTubeColors
import com.kintmin.presentation.gesture.timeline.TimelineViewportState
import com.kintmin.presentation.gesture.timeline.rememberTimelineViewportState
import com.kintmin.presentation.ui.karaoke_pitch.NOTE_SELECTION_FILL_ALPHA
import com.kintmin.presentation.ui.karaoke_pitch.PAST_NOTE_ALPHA

private val BLACK_KEYS = setOf(1, 3, 6, 8, 10)

/** 반음 칸이 얇아져도 음표가 실선처럼 보이지 않게 막대에 남기는 두께. */
private val MIN_BAR_HEIGHT = 6.dp

/** 이보다 얇은 칸에서는 흑건 줄무늬가 촘촘해 음표보다 눈에 띈다. */
private val MIN_SHADED_ROW_HEIGHT = 12.dp

/**
 * 음표를 시간(가로)과 음 높이(세로)로 펼친다. 세로 범위는 보이는 구간의 음표에 맞춰 부드럽게 옮긴다.
 * 재생선에 닿은 음표는 색과 함께 두께도 바꿔, 색을 구분하지 못해도 지금 음을 알 수 있게 한다.
 *
 * [gestures] 는 처음 한 번만 붙는다. 바뀌는 값은 그 안에서 람다로 읽는다.
 * [isRangeFrozen] 이면 세로 범위를 옮기지 않는다 — 끄는 중에 음표가 손가락 밑에서 튀지 않게 한다.
 * [rowHeight] 를 주면 한 칸이 그 높이가 되도록 음역을 넓혀 보인다. 노래방 채점 화면처럼 음 사이를 좁혀
 * 선율의 모양을 본다.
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
    isRangeSticky: Boolean = false,
    rowHeight: Dp? = null,
) {
    val colors = JellyTubeTheme.colors
    val selectedIndex = selectedIndices.singleOrNull()
    val currentGestures by rememberUpdatedState(gestures)
    val lastRange = remember { mutableStateOf(visiblePitchRange(notes, viewport.visibleStartMs, viewport.visibleEndMs)) }
    val targetRange = when {
        isRangeFrozen -> lastRange.value
        isRangeSticky -> stickyPitchRange(lastRange.value, notes, viewport.visibleStartMs, viewport.visibleEndMs)
        else -> visiblePitchRange(notes, viewport.visibleStartMs, viewport.visibleEndMs)
    }
    SideEffect { lastRange.value = targetRange }
    var heightPx by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { rowHeight?.toPx() }
    val shownRange = if (rowHeightPx == null) targetRange else rangeForRowHeight(targetRange, heightPx, rowHeightPx)
    val low by animateFloatAsState(shownRange.first, label = "pitchRangeLow")
    val high by animateFloatAsState(shownRange.second, label = "pitchRangeHigh")
    val axis = { PitchRollAxis(low = low, high = high, heightPx = heightPx) }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = ChartLabelStyle.copy(color = colors.contentMuted)
    val surface = MaterialTheme.colorScheme.surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            // 위아래로 한 행씩 더 그리므로 영역 밖을 잘라 낸다
            .clipToBounds()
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
        val isShaded = rowHeight >= MIN_SHADED_ROW_HEIGHT.toPx()
        for (midi in low.toInt() - 1..high.toInt() + 1) {
            val top = yOf(midi)
            if (isShaded && midi.mod(12) in BLACK_KEYS) {
                drawRect(color = colors.subtleFill, topLeft = Offset(0f, top), size = Size(size.width, rowHeight))
            }
            if (midi.mod(12) == 0) {
                drawLine(colors.outlineSubtle, Offset(0f, top + rowHeight), Offset(size.width, top + rowHeight), 1.dp.toPx())
                drawText(textMeasurer, "C${midi / 12 - 1}", Offset(4.dp.toPx(), top), labelStyle)
            }
        }

        val now = positionMs.value
        val minBarHeight = MIN_BAR_HEIGHT.toPx()
        notes.forEachIndexed { index, note ->
            val left = viewport.xOf(note.startMs)
            val right = viewport.xOf(note.endMs)
            if (right < 0f || left > size.width) return@forEachIndexed
            val isActive = now in note.startMs until note.endMs
            val isSelected = index in selectedIndices
            val inset = if (isActive || isSelected) 0f else rowHeight * 0.15f
            val barHeight = maxOf(rowHeight - inset * 2, minBarHeight)
            // 칸보다 두꺼우면 칸 가운데에 걸쳐 그린다
            val topLeft = Offset(left, yOf(note.midi) + (rowHeight - barHeight) / 2)
            val barSize = Size((right - left).coerceAtLeast(2f), barHeight)
            val corner = CornerRadius(minOf(barHeight / 2, 4.dp.toPx()))
            val isPast = note.endMs <= now
            drawRoundRect(
                color = if (isActive) colors.accentLight else colors.accentDeep.copy(alpha = if (isPast) PAST_NOTE_ALPHA else 1f),
                topLeft = topLeft,
                size = barSize,
                cornerRadius = corner,
            )
            if (isActive || isSelected) {
                val strokeWidth = if (isSelected) 3.dp.toPx() else 2.dp.toPx()
                drawRoundRect(colors.accentContent, topLeft, barSize, corner, style = Stroke(width = strokeWidth))
            }
            if (index == selectedIndex) drawNoteHandles(colors = colors, left, right, yOf(note.midi), rowHeight)
        }

        val grabbedNote = selectedIndex?.let { notes.getOrNull(it) }
        if (grabbedNote != null && grabbedEdge != null) {
            val edgeMs = if (grabbedEdge == PitchNoteSheet.Edge.Start) grabbedNote.startMs else grabbedNote.endMs
            drawRect(
                color = colors.accentContent,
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
            drawRect(colors.accentContent.copy(alpha = NOTE_SELECTION_FILL_ALPHA), topLeft, boxSize)
            drawRect(colors.accentContent, topLeft, boxSize, style = Stroke(width = 1.dp.toPx()))
        }

        drawPlayhead(colors = colors, viewport.xOf(now))
    }
}

/** 고르기 사각형. 행 단위로 그려 어느 높이까지 걸리는지 보이게 한다. */
data class SelectionRect(val fromMs: Long, val toMs: Long, val fromMidi: Int, val toMidi: Int)

/**
 * 고른 음표 양 끝의 손잡이. 막대보다 위아래로 삐져나와, 막대가 얇아도 잡을 곳이 보인다.
 * 막대가 짧으면 손잡이를 막대 바깥에 붙여, 손잡이가 막대를 덮어 음표가 보이지 않는 일을 막는다.
 */
private fun DrawScope.drawNoteHandles(colors: JellyTubeColors, left: Float, right: Float, rowTop: Float, rowHeight: Float) {
    val width = 6.dp.toPx()
    val overhang = 6.dp.toPx()
    val handleSize = Size(width, rowHeight + overhang * 2)
    val corner = CornerRadius(width / 2)
    val isShort = right - left < width * 4
    listOf(
        if (isShort) left - width else left - width / 2,
        if (isShort) right else right - width / 2,
    ).forEach { x ->
        drawRoundRect(
            color = colors.accentContent,
            topLeft = Offset(x, rowTop - overhang),
            size = handleSize,
            cornerRadius = corner,
        )
    }
}

private fun DrawScope.drawPlayhead(colors: JellyTubeColors, x: Float) {
    val halfWidth = 1.dp.toPx()
    // 0초와 끝에서 선의 절반이 화면 밖으로 잘리지 않게 안쪽으로 붙인다.
    val left = (x - halfWidth).coerceIn(0f, size.width - halfWidth * 2)
    drawRect(
        color = colors.accentMid,
        topLeft = Offset(left, 0f),
        size = Size(2.dp.toPx(), size.height),
    )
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
