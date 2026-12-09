package com.kintmin.presentation.ui.karaoke_pitch.view

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.domain.karaoke_pitch.model.PitchNote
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
 */
@Composable
fun KaraokePitchRollView(
    modifier: Modifier,
    viewport: TimelineViewportState,
    notes: List<PitchNote>,
    positionMs: State<Long>,
    onSeek: (Long) -> Unit,
) {
    val currentOnSeek by rememberUpdatedState(onSeek)
    val (targetLow, targetHigh) = visiblePitchRange(notes, viewport.visibleStartMs, viewport.visibleEndMs)
    val low by animateFloatAsState(targetLow, label = "pitchRangeLow")
    val high by animateFloatAsState(targetHigh, label = "pitchRangeHigh")
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 10.sp, color = contentMuted)
    val surface = MaterialTheme.colorScheme.surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { viewport.updateWidth(it.width.toFloat()) }
            .pointerInput(viewport) { karaokePitchRollGestures(viewport) { ms -> currentOnSeek(ms) } },
    ) {
        val rowHeight = size.height / (high - low + 1)
        fun yOf(midi: Int): Float = (high - midi) * rowHeight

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
        notes.forEach { note ->
            val left = viewport.xOf(note.startMs)
            val right = viewport.xOf(note.endMs)
            if (right < 0f || left > size.width) return@forEach
            val isActive = now in note.startMs until note.endMs
            val inset = if (isActive) 0f else rowHeight * 0.15f
            val topLeft = Offset(left, yOf(note.midi) + inset)
            val barSize = Size((right - left).coerceAtLeast(2f), rowHeight - inset * 2)
            val isPast = note.endMs <= now
            drawRoundRect(
                color = if (isActive) accentLight else accentDeep.copy(alpha = if (isPast) 0.5f else 1f),
                topLeft = topLeft,
                size = barSize,
                cornerRadius = corner,
            )
            if (isActive) {
                drawRoundRect(accentContent, topLeft, barSize, corner, style = Stroke(width = 2.dp.toPx()))
            }
        }

        drawPlayhead(viewport.xOf(now))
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
            onSeek = {},
        )
    }
}
