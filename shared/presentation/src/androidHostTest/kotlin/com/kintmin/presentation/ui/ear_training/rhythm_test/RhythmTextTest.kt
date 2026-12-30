package com.kintmin.presentation.ui.ear_training.rhythm_test

import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.presentation.ui.melody_edit.view.melodyRollRows
import org.junit.Assert.assertEquals
import org.junit.Test

class RhythmTextTest {

    @Test
    fun `줄의 이름과 차례가 멜로디 만들기의 드럼과 같다`() {
        val rows = melodyRollRows(MelodyInstrument.DRUMS).filter { row -> RhythmLine.entries.any { it.drumMidi == row.midi } }

        assertEquals(rows.map { it.midi to it.label }, RhythmLine.entries.filter { it.drumMidi != null }.map { it.drumMidi to it.label })
    }
}
