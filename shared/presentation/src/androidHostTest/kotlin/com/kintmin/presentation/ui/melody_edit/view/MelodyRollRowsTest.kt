package com.kintmin.presentation.ui.melody_edit.view

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.rule.MelodyMixer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class MelodyRollRowsTest {

    private val rowHeight = 10f
    private val height = rowHeight * 20

    private fun rowsAround(midi: Int) =
        MelodyRollRowsState(melodyRollRows(MelodyInstrument.LEAD), rowHeight, initialMidi = midi).apply { updateHeight(height) }

    private fun MelodyRollRowsState.topsOf(midis: List<Int>) = midis.map { topOf(rowOf(it)) }

    @Test
    fun `화면 밖에 붙은 음은 보이는 자리로 옮기고, 이미 다 보이면 보던 자리를 그대로 둔다`() {
        val chord = listOf(48, 52, 55, 60)
        val rows = rowsAround(midi = 84)

        rows.reveal(chord)
        val revealed = rows.topsOf(chord)
        rows.reveal(chord.drop(1))

        assertTrue("$revealed", revealed.all { it >= 0f && it + rowHeight <= height })
        assertEquals(revealed, rows.topsOf(chord))
    }

    @Test
    fun `건반 사이의 음은 제 줄과 걸친 줄의 절반을 눌러 잡고, 건반의 음은 제 줄에서만 잡힌다`() {
        val rows = rowsAround(midi = 60)
        val top = rows.topOf(rows.rowOf(60))
        fun touchedAt(note: MelodyNote) = listOf(-0.75f, -0.25f, 0.25f, 0.75f, 1.25f).map { rows.isOn(note, top + it * rowHeight) }

        assertEquals(listOf(false, false, true, true, false), touchedAt(MelodyNote(0, 480, 60)))
        assertEquals(listOf(false, true, true, true, false), touchedAt(MelodyNote(0, 480, 60, cents = 50)))
    }

    @Test
    fun `악기마다 찍을 수 있는 줄은 모두 소리를 낸다`() = MelodyInstrument.entries.forEach { instrument ->
        melodyRollRows(instrument).forEach { row ->
            val layer = MelodyNoteLayer(instrument, listOf(MelodyNote(0, MelodyNote.TICKS_PER_BEAT, row.midi)))
            val out = FloatArray(4_800 * 2)
            MelodyMixer(listOf(layer), bpm = 120.0, sampleRate = 48_000, pcmOf = { null }).render(out, frameCount = 4_800)

            assertTrue("$instrument ${row.midi}", out.any { abs(it) > 0.01f })
        }
    }
}
