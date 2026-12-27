package com.kintmin.presentation.ui.chord_studio.text

import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.EditedNotes
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordPlacementTextTest {

    private val edit = EditedNotes(0, 1920, bass = 36, tones = setOf(0, 4, 7), dynamics = ChordDynamics.NORMAL, notes = emptyList())

    @Test
    fun `치는 방식을 바꾸면 고친 것이 사라진다는 말은 반주를 손으로 고쳤을 때만 있다`() {
        val saying = (listOf(null) + ChordRole.entries).filter { edited ->
            val edits = ChordRole.entries.associateWith { role -> listOf(edit).filter { role == edited } }
            ChordPlacement(MelodyScore(), layerIndex = null, startTick = 0, edits = edits).editedMark != null
        }

        assertEquals(listOf(ChordRole.CHORDS, ChordRole.BASS), saying)
    }
}
