package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface ChordStudioIntent {
    data class OnSelectFeeling(val feeling: ChordFeeling?) : ChordStudioIntent
    data class OnSelectStyle(val style: ChordStyle?) : ChordStudioIntent
    data class OnSelectPattern(val pattern: ChordPattern) : ChordStudioIntent
    data class OnSelectInstrument(val instrument: MelodyInstrument) : ChordStudioIntent
    data class OnClickSample(val sample: ChordSample) : ChordStudioIntent
    data class OnClickShowChord(val sample: ChordSample) : ChordStudioIntent
    data object OnDismissChord : ChordStudioIntent

    data class OnStartLinking(val progression: ChordProgression) : ChordStudioIntent
    data object OnClickResumeLinking : ChordStudioIntent
    data object OnCloseLinking : ChordStudioIntent
    data class OnClickLink(val next: LinkedChord) : ChordStudioIntent, ThrottledIntent
    data class OnSelectStart(val start: PitchName) : ChordStudioIntent
    data object OnClickUndo : ChordStudioIntent
    data object OnClickRedo : ChordStudioIntent

    data object OnStop : ChordStudioIntent
}
