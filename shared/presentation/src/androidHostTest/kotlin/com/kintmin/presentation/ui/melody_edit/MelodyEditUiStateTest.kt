package com.kintmin.presentation.ui.melody_edit

import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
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
}
