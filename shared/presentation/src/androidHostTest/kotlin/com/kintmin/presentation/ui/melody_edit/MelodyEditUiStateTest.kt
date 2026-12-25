package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.songOver
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.extension.label
import org.junit.Assert.assertEquals
import org.junit.Test

class MelodyEditUiStateTest {

    private fun layer(instrument: MelodyInstrument) = MelodyNoteLayer(instrument, listOf(MelodyNote(0, 480, 60)))

    private val lead = layer(MelodyInstrument.LEAD)
    private val bass = layer(MelodyInstrument.BASS)
    private val drums = layer(MelodyInstrument.DRUMS)

    private fun ghostsOf(openedIndex: Int, vararg layers: MelodyNoteLayer) =
        MelodyEditUiState(score = MelodyScore(layers = layers.toList()), openedLayerIndex = openedIndex).ghostLayers

    @Test
    fun `소리가 나는 다른 멜로디 레이어만 뒤에 깐다`() {
        assertEquals(listOf(bass), ghostsOf(0, lead, bass, drums))
        assertEquals(emptyList<MelodyNoteLayer>(), ghostsOf(0, lead, bass.copy(isMuted = true), bass.copy(volume = 0f)))
        assertEquals(emptyList<MelodyNoteLayer>(), ghostsOf(2, lead, bass, drums))
    }

    @Test
    fun `붙인 화음의 레이어는 어떤 소리로 치든 맡은 일로 부르고, 직접 만든 레이어는 소리로 부른다`() {
        val song = SongTheme.RAINY_WINDOW.run { songOver(flows.first().progression, placement = null) }
        val titles = listOf(MelodyInstrument.LEAD, MelodyInstrument.SOFT_LEAD, MelodyInstrument.ARPEGGIO).map { instrument ->
            val pasted = performChords(song, ChordPattern.BLOCK, instrument).score
            val state = MelodyEditUiState(score = pasted.copy(layers = pasted.layers + layer(instrument)))

            assertEquals(instrument.label, state.titleOf(pasted.layers.size))
            pasted.chordSections.single().parts.associate { it.role to state.titleOf(checkNotNull(it.layerIndex)) }
        }

        assertEquals(1, titles.distinct().size)
        assertEquals(ChordRole.entries.size, titles.first().values.distinct().size)
    }
}
