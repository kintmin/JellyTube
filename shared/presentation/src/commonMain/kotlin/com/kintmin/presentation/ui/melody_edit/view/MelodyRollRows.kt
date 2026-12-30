package com.kintmin.presentation.ui.melody_edit.view

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.presentation.ui.melody_edit.rowOf

data class MelodyRollRow(val midi: Int, val label: String?, val isShaded: Boolean)

private val BLACK_KEYS = setOf(1, 3, 6, 8, 10)

private val PITCH_ROWS = MelodyNote.PITCH_RANGE.reversed().map { midi ->
    MelodyRollRow(
        midi = midi,
        label = if (midi % 12 == 0) "C${midi / 12 - 1}" else null,
        isShaded = midi % 12 in BLACK_KEYS,
    )
}

/** 음 높이가 드럼 소리를 고르는 규칙은 `ChipWaveform.DRUM_KIT` 이 갖는다. */
private val DRUM_ROWS = listOf(
    49 to "크래시",
    46 to "열린 햇",
    42 to "닫힌 햇",
    45 to "탐",
    38 to "스네어",
    36 to "킥",
).mapIndexed { index, (midi, label) -> MelodyRollRow(midi = midi, label = label, isShaded = index % 2 == 1) }

private val ACOUSTIC_DRUM_ROWS = DRUM_ROWS.filter { it.midi == 38 || it.midi == 36 }

fun melodyRollRows(instrument: MelodyInstrument): List<MelodyRollRow> = when {
    instrument == MelodyInstrument.ACOUSTIC_DRUMS -> ACOUSTIC_DRUM_ROWS
    instrument.isDrums -> DRUM_ROWS
    else -> PITCH_ROWS
}

/** 피아노 롤의 세로 위치. 건반과 음표 칸이 함께 읽는다. */
@Stable
class MelodyRollRowsState(
    val rows: List<MelodyRollRow>,
    private val minRowHeightPx: Float,
    private val initialMidi: Int,
) {
    private var heightPx by mutableFloatStateOf(0f)
    private var offsetPx by mutableFloatStateOf(0f)

    /** 행이 몇 개 없으면 화면을 채운다. */
    val rowHeightPx: Float get() = maxOf(minRowHeightPx, heightPx / rows.size)

    fun updateHeight(heightPx: Float) {
        val isFirst = this.heightPx == 0f
        this.heightPx = heightPx
        if (isFirst) offsetPx = rowOf(initialMidi) * rowHeightPx - heightPx / 2
        pan(0f)
    }

    fun pan(dyPx: Float) {
        offsetPx = (offsetPx - dyPx).coerceIn(0f, (rows.size * rowHeightPx - heightPx).coerceAtLeast(0f))
    }

    /** [midis] 가 다 보이지 않으면 그 음들이 화면 가운데에 오게 옮긴다. */
    fun reveal(midis: List<Int>) {
        val tops = midis.map { topOf(rowOf(it)) }
        if (heightPx == 0f || tops.all { it >= 0f && it + rowHeightPx <= heightPx }) return
        offsetPx += (tops.min() + tops.max() + rowHeightPx - heightPx) / 2
        pan(0f)
    }

    fun topOf(row: Int): Float = row * rowHeightPx - offsetPx

    /** 건반 사이의 음은 두 줄에 걸친다. */
    fun topOf(note: MelodyNote): Float = topOf(rowOf(note.midi)) - rowHeightPx * note.cents / 100

    /** [y] 가 [note] 의 줄이나, 걸쳐 그린 자리에 드는가. */
    fun isOn(note: MelodyNote, y: Float): Boolean = rowAt(y) == rowOf(note.midi) || y - topOf(note) in 0f..<rowHeightPx

    fun rowOf(midi: Int): Int = rows.rowOf(midi)

    fun rowAt(y: Float): Int = ((y + offsetPx) / rowHeightPx).toInt().coerceIn(rows.indices)

    fun visibleRowAt(y: Float): Int = rowAt(y.coerceIn(0f, (heightPx - 1).coerceAtLeast(0f)))

    fun midiAt(y: Float): Int = rows[rowAt(y)].midi
}

/** 처음 열 때 화면 가운데에 둘 음. 이미 찍은 음이 있으면 그 음들이 보이게 한다. */
fun initialMidiOf(layer: MelodyNoteLayer): Int = when {
    layer.instrument.isDrums -> melodyRollRows(layer.instrument).first().midi
    layer.notes.isNotEmpty() -> layer.notes.sumOf { it.midi } / layer.notes.size
    layer.instrument.isBass -> 43
    else -> 72
}
