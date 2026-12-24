package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordPerformance

sealed interface ChordStudioEvent {
    /** 만들던 곡에서 열었을 때만 온다. */
    data class Paste(val chords: ChordPerformance) : ChordStudioEvent

    data class NavigateToMelodyEdit(val projectId: Int) : ChordStudioEvent
    data class ShowToast(val message: String) : ChordStudioEvent
}
