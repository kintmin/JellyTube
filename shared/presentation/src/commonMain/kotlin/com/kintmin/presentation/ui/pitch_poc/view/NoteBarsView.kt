package com.kintmin.presentation.ui.pitch_poc.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kintmin.domain.pitch.model.VocalNote
import com.kintmin.presentation.theme.JellyTubeTheme

private val NoteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
private val DpPerSecond = 40.dp
private val RowHeight = 8.dp

/** 노래방 화면처럼 음표를 가로 막대로 그린다. 곡 전체를 가로로 스크롤한다. */
@Composable
fun NoteBarsView(
    notes: List<VocalNote>,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    if (notes.isEmpty()) return
    val low = notes.minOf { it.midi } - 2
    val high = notes.maxOf { it.midi } + 2
    val barColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .width(DpPerSecond * (durationMs / 1000f))
            .height(RowHeight * (high - low + 1)),
    ) {
        val pxPerMs = DpPerSecond.toPx() / 1000f
        val row = RowHeight.toPx()
        fun y(midi: Int) = (high - midi) * row
        for (midi in low..high) {
            if (midi % 12 == 0) drawLine(gridColor, Offset(0f, y(midi) + row), Offset(size.width, y(midi) + row))
        }
        var second = 0
        while (second * 1000L < durationMs) {
            if (second % 10 == 0) {
                drawLine(gridColor, Offset(second * 1000 * pxPerMs, 0f), Offset(second * 1000 * pxPerMs, size.height))
                drawText(textMeasurer, "${second}s", Offset(second * 1000 * pxPerMs + 2, 0f), TextStyle(color = labelColor, fontSize = 8.sp))
            }
            second++
        }
        for (note in notes) {
            drawRect(
                color = barColor,
                topLeft = Offset(note.startMs * pxPerMs, y(note.midi) + 1),
                size = Size((note.endMs - note.startMs) * pxPerMs, row - 2),
            )
            drawText(
                textMeasurer,
                "${NoteNames[note.midi % 12]}${note.midi / 12 - 1}",
                Offset(note.startMs * pxPerMs, y(note.midi) - row),
                TextStyle(color = labelColor, fontSize = 7.sp),
            )
        }
    }
}

@Preview
@Composable
fun NoteBarsViewPreview() {
    JellyTubeTheme {
        NoteBarsView(
            notes = listOf(VocalNote(0, 400, 62), VocalNote(400, 1200, 63), VocalNote(1400, 1700, 67)),
            durationMs = 3000,
        )
    }
}
