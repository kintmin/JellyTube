package com.kintmin.presentation.ui.karaoke_pitch

sealed interface KaraokePitchEvent {
    data class NavigateToNoteEdit(val audioMediaId: Int) : KaraokePitchEvent
}
