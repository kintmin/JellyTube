package com.kintmin.presentation.ui.audio_add.melody_shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.rule.MelodyProjectName
import com.kintmin.domain.melody_studio.usecase.CreateMelodyProjectUseCase
import com.kintmin.domain.melody_studio.usecase.DeleteMelodyProjectUseCase
import com.kintmin.domain.melody_studio.usecase.FetchSavingMelodyProjectIdsFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchUnfinishedMelodyProjectsFlowUseCase
import com.kintmin.domain.melody_studio.usecase.RenameMelodyProjectUseCase
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.audio_add.relativeDateLabel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.milliseconds

class MelodyShelfViewModel(
    fetchUnfinishedMelodyProjectsFlowUseCase: FetchUnfinishedMelodyProjectsFlowUseCase,
    fetchSavingMelodyProjectIdsFlowUseCase: FetchSavingMelodyProjectIdsFlowUseCase,
    private val createMelodyProjectUseCase: CreateMelodyProjectUseCase,
    private val renameMelodyProjectUseCase: RenameMelodyProjectUseCase,
    private val deleteMelodyProjectUseCase: DeleteMelodyProjectUseCase,
) : ViewModel() {

    private val nameDialog = MutableStateFlow<MelodyShelfUiState.NameDialog?>(null)
    private val projectToDelete = MutableStateFlow<MelodyShelfUiState.Project?>(null)

    val uiState: StateFlow<MelodyShelfUiState> = combine(
        fetchUnfinishedMelodyProjectsFlowUseCase(),
        fetchSavingMelodyProjectIdsFlowUseCase(),
        nameDialog,
        projectToDelete,
    ) { projects, savingIds, nameDialog, projectToDelete ->
        val today = todayLocalDate()
        MelodyShelfUiState(
            projectList = projects.map { it.toUiState(isSaving = it.id in savingIds, today = today) },
            nameDialog = nameDialog,
            projectToDelete = projectToDelete,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MelodyShelfUiState())

    private val eventChannel = Channel<MelodyShelfEvent>(Channel.BUFFERED)
    val eventFlow: Flow<MelodyShelfEvent> = eventChannel.receiveAsFlow()

    private val intents = Channel<MelodyShelfIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: MelodyShelfIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: MelodyShelfIntent) {
        when (intent) {
            MelodyShelfIntent.OnClickCreate -> nameDialog.value = MelodyShelfUiState.NameDialog(
                projectId = null,
                initialName = MelodyProjectName.suggest(uiState.value.projectList.map { it.name }),
            )
            is MelodyShelfIntent.OnClickProject -> viewModelScope.launch {
                eventChannel.send(MelodyShelfEvent.NavigateToMelodyEdit(intent.projectId))
            }
            is MelodyShelfIntent.OnClickRename ->
                nameDialog.value = MelodyShelfUiState.NameDialog(intent.project.id, intent.project.name)
            is MelodyShelfIntent.OnConfirmName -> confirmName(intent.name)
            MelodyShelfIntent.OnDismissNameDialog -> nameDialog.value = null
            is MelodyShelfIntent.OnClickDelete -> projectToDelete.value = intent.project
            MelodyShelfIntent.OnConfirmDelete -> delete()
            MelodyShelfIntent.OnDismissDeleteDialog -> projectToDelete.value = null
        }
    }

    private fun confirmName(name: String) {
        val dialog = nameDialog.value ?: return
        nameDialog.value = null
        viewModelScope.launch {
            if (dialog.projectId == null) {
                createMelodyProjectUseCase(name)
                    .onSuccess { eventChannel.send(MelodyShelfEvent.NavigateToMelodyEdit(it)) }
                    .onFailure {
                        eventChannel.send(
                            MelodyShelfEvent.ShowToast("프로젝트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                        )
                    }
            } else {
                renameMelodyProjectUseCase(dialog.projectId, name)
                    .onFailure { eventChannel.send(MelodyShelfEvent.ShowToast("이름을 바꾸지 못했습니다.")) }
            }
        }
    }

    private fun delete() {
        val project = projectToDelete.value ?: return
        projectToDelete.value = null
        viewModelScope.launch {
            deleteMelodyProjectUseCase(project.id)
                .onFailure { eventChannel.send(MelodyShelfEvent.ShowToast("프로젝트를 삭제하지 못했습니다.")) }
        }
    }
}

private fun MelodyProject.toUiState(isSaving: Boolean, today: LocalDate) = MelodyShelfUiState.Project(
    id = id,
    name = name,
    score = score,
    playTime = score.msOf(score.endTick).milliseconds.to_hh_colon_mm_colon_ss(),
    changedDate = relativeDateLabel(changedTime.date, today),
    isSaving = isSaving,
)
