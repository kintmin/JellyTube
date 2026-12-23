package com.kintmin.presentation.ui.audio_add.melody_shelf

import com.kintmin.presentation.mvi.ThrottledIntent

sealed interface MelodyShelfIntent {
    data object OnClickCreate : MelodyShelfIntent, ThrottledIntent
    data class OnClickProject(val projectId: Int) : MelodyShelfIntent, ThrottledIntent
    data class OnClickRename(val project: MelodyShelfUiState.Project) : MelodyShelfIntent
    data class OnConfirmName(val name: String) : MelodyShelfIntent, ThrottledIntent
    data object OnDismissNameDialog : MelodyShelfIntent
    data class OnClickDelete(val project: MelodyShelfUiState.Project) : MelodyShelfIntent
    data object OnConfirmDelete : MelodyShelfIntent, ThrottledIntent
    data object OnDismissDeleteDialog : MelodyShelfIntent
}
