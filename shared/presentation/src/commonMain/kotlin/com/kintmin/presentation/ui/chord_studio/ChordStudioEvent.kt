package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordPerformance

sealed interface ChordStudioEvent {
    /** 만들던 곡에서 열었을 때만 온다. */
    data class Paste(val chords: ChordPerformance) : ChordStudioEvent

    data class NavigateToMelodyEdit(val projectId: Int) : ChordStudioEvent

    /** 곡으로 저장하기 시작해, 여기서 더 할 일이 없다. */
    data object NavigateToBack : ChordStudioEvent
    data class ShowToast(val message: String) : ChordStudioEvent
}
