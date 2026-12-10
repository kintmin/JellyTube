package com.kintmin.presentation.ui.karaoke_pitch

import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.KaraokePitchEditScreenRoute

sealed interface KaraokePitchEvent {
    data class NavigateToNoteEdit(val route: KaraokePitchEditScreenRoute) : KaraokePitchEvent
}
