package com.kintmin.presentation.ui.music_making

import com.kintmin.presentation.mvi.ThrottledIntent
import kotlinx.datetime.LocalDateTime

sealed interface MelodyProjectsIntent {
    data object OnClickCreate : MelodyProjectsIntent, ThrottledIntent
    data class OnSelectFilter(val filter: MelodyProjectsUiState.Filter) : MelodyProjectsIntent
    data class OnShowProject(val projectId: Int, val changedTime: LocalDateTime) : MelodyProjectsIntent
    data class OnClickProject(val projectId: Int) : MelodyProjectsIntent, ThrottledIntent
    data class OnClickRename(val project: MelodyProjectsUiState.Project) : MelodyProjectsIntent
    data class OnConfirmName(val name: String) : MelodyProjectsIntent, ThrottledIntent
    data object OnDismissNameDialog : MelodyProjectsIntent
    data class OnClickDelete(val project: MelodyProjectsUiState.Project) : MelodyProjectsIntent
    data object OnConfirmDelete : MelodyProjectsIntent, ThrottledIntent
    data object OnDismissDeleteDialog : MelodyProjectsIntent
}
