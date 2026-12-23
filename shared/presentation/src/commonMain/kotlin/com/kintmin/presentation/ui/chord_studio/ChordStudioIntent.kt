package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.melody_studio.model.MelodyInstrument

sealed interface ChordStudioIntent {
    data class OnSelectFeeling(val feeling: ChordFeeling?) : ChordStudioIntent
    data class OnSelectStyle(val style: ChordStyle?) : ChordStudioIntent
    data class OnSelectPattern(val pattern: ChordPattern) : ChordStudioIntent
    data class OnSelectInstrument(val instrument: MelodyInstrument) : ChordStudioIntent
    data class OnClickSample(val sample: ChordSample) : ChordStudioIntent
    data class OnClickShowChord(val sample: ChordSample) : ChordStudioIntent
    data object OnDismissChord : ChordStudioIntent
    data object OnStop : ChordStudioIntent
}
