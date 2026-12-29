package com.kintmin.presentation.ui.music_making

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.rule.MelodyProjectName
import com.kintmin.domain.melody_studio.usecase.CreateMelodyProjectUseCase
import com.kintmin.domain.melody_studio.usecase.DeleteMelodyProjectUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectsFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchSavingMelodyProjectIdsFlowUseCase
import com.kintmin.domain.melody_studio.usecase.RenameMelodyProjectUseCase
import com.kintmin.presentation.extension.relativeDateLabel
import com.kintmin.presentation.extension.to_hh_colon_mm_colon_ss
import com.kintmin.presentation.mvi.collectIntents
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration.Companion.milliseconds

class MelodyProjectsViewModel(
    fetchMelodyProjectsFlowUseCase: FetchMelodyProjectsFlowUseCase,
    fetchSavingMelodyProjectIdsFlowUseCase: FetchSavingMelodyProjectIdsFlowUseCase,
    private val fetchMelodyProjectFlowUseCase: FetchMelodyProjectFlowUseCase,
    private val createMelodyProjectUseCase: CreateMelodyProjectUseCase,
    private val renameMelodyProjectUseCase: RenameMelodyProjectUseCase,
    private val deleteMelodyProjectUseCase: DeleteMelodyProjectUseCase,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow<MelodyProjectsUiState.Filter?>(null)
    private val nameDialog = MutableStateFlow<MelodyProjectsUiState.NameDialog?>(null)
    private val projectToDelete = MutableStateFlow<MelodyProjectsUiState.Project?>(null)

    private val requestedScores = mutableMapOf<Int, LocalDateTime>()
    /** 읽어 봤지만 읽을 수 없는 악보는 null 로 담는다. */
    private val scores = MutableStateFlow<Map<Int, MelodyScore?>>(emptyMap())

    private val projectsWithScore = combine(fetchMelodyProjectsFlowUseCase(), scores) { projects, scores ->
        projects.map { it to scores[it.id] }
    }

    val uiState: StateFlow<MelodyProjectsUiState> = combine(
        projectsWithScore,
        fetchSavingMelodyProjectIdsFlowUseCase(),
        selectedFilter,
        nameDialog,
        projectToDelete,
    ) { projects, savingIds, selectedFilter, nameDialog, projectToDelete ->
        val today = todayLocalDate()
        MelodyProjectsUiState(
            projectList = projects.map { (project, score) ->
                project.toUiState(score = score, isSaving = project.id in savingIds, today = today)
            },
            selectedFilter = selectedFilter,
            nameDialog = nameDialog,
            projectToDelete = projectToDelete,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MelodyProjectsUiState())

    private val eventChannel = Channel<MelodyProjectsEvent>(Channel.BUFFERED)
    val eventFlow: Flow<MelodyProjectsEvent> = eventChannel.receiveAsFlow()

    private val intents = Channel<MelodyProjectsIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        // 화면은 첫 구성이 끝나야 구독한다. 그 사이에 쿼리가 돌게 먼저 구독한다.
        viewModelScope.launch { uiState.first { it.projectList != null } }
    }

    fun sendIntent(intent: MelodyProjectsIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: MelodyProjectsIntent) {
        when (intent) {
            MelodyProjectsIntent.OnClickCreate -> nameDialog.value = MelodyProjectsUiState.NameDialog(
                projectId = null,
                initialName = MelodyProjectName.suggest(uiState.value.projectList.orEmpty().map { it.name }),
            )
            is MelodyProjectsIntent.OnSelectFilter -> selectedFilter.value = intent.filter
            is MelodyProjectsIntent.OnShowProject -> loadScore(intent.projectId, intent.changedTime)
            is MelodyProjectsIntent.OnClickProject -> viewModelScope.launch {
                val isUnreadable = intent.projectId in scores.value && scores.value[intent.projectId] == null
                eventChannel.send(
                    if (isUnreadable) {
                        MelodyProjectsEvent.ShowUnreadableDialog
                    } else {
                        MelodyProjectsEvent.NavigateToMelodyEdit(intent.projectId)
                    },
                )
            }
            is MelodyProjectsIntent.OnClickRename ->
                nameDialog.value = MelodyProjectsUiState.NameDialog(intent.project.id, intent.project.name)
            is MelodyProjectsIntent.OnConfirmName -> confirmName(intent.name)
            MelodyProjectsIntent.OnDismissNameDialog -> nameDialog.value = null
            is MelodyProjectsIntent.OnClickDelete -> projectToDelete.value = intent.project
            MelodyProjectsIntent.OnConfirmDelete -> delete()
            MelodyProjectsIntent.OnDismissDeleteDialog -> projectToDelete.value = null
        }
    }

    private fun loadScore(projectId: Int, changedTime: LocalDateTime) {
        if (requestedScores.put(projectId, changedTime) == changedTime) return
        viewModelScope.launch {
            val score = fetchMelodyProjectFlowUseCase(projectId).first()?.score
            scores.update { it + (projectId to score) }
        }
    }

    private fun confirmName(name: String) {
        val dialog = nameDialog.value ?: return
        nameDialog.value = null
        viewModelScope.launch {
            if (dialog.projectId == null) {
                createMelodyProjectUseCase(name)
                    .onSuccess { eventChannel.send(MelodyProjectsEvent.NavigateToMelodyEdit(it)) }
                    .onFailure {
                        eventChannel.send(
                            MelodyProjectsEvent.ShowToast("프로젝트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                        )
                    }
            } else {
                renameMelodyProjectUseCase(dialog.projectId, name)
                    .onFailure { eventChannel.send(MelodyProjectsEvent.ShowToast("이름을 바꾸지 못했습니다.")) }
            }
        }
    }

    private fun delete() {
        val project = projectToDelete.value ?: return
        projectToDelete.value = null
        viewModelScope.launch {
            deleteMelodyProjectUseCase(project.id)
                .onFailure { eventChannel.send(MelodyProjectsEvent.ShowToast("프로젝트를 삭제하지 못했습니다.")) }
        }
    }
}

private fun MelodyProjectSummary.toUiState(score: MelodyScore?, isSaving: Boolean, today: LocalDate) = MelodyProjectsUiState.Project(
    id = id,
    name = name,
    score = score,
    playTime = score?.endMs?.milliseconds?.to_hh_colon_mm_colon_ss(),
    changedTime = changedTime,
    changedDate = relativeDateLabel(changedTime.date, today),
    isUnfinished = isUnfinished,
    hasSong = audioMediaId != null,
    isSaving = isSaving,
)
