package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordPerformance

sealed interface ChordStudioEvent {
    data class Paste(val chords: ChordPerformance) : ChordStudioEvent
}
