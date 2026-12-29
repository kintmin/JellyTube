package com.kintmin.presentation.ui.data_migration_share_melody_project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectsFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.data_migration_share_melody_project.list.toDataMigrationShareMelodyProjectListItemUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DataMigrationShareMelodyProjectViewModel constructor(
    fetchMelodyProjectsFlowUseCase: FetchMelodyProjectsFlowUseCase,
    private val fetchMelodyProjectFlowUseCase: FetchMelodyProjectFlowUseCase,
) : ViewModel() {

    private val checkedProjectIdList = MutableStateFlow(listOf<Int>())

    private val requestedScoreIds = mutableSetOf<Int>()
    private val scores = MutableStateFlow<Map<Int, MelodyScore>>(emptyMap())

    private val projectListFlow: StateFlow<List<MelodyProjectSummary>> = fetchMelodyProjectsFlowUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<DataMigrationShareMelodyProjectUiState> = combine(
        projectListFlow,
        checkedProjectIdList,
        scores,
    ) { projects, checkedIds, scores ->
        val today = todayLocalDate()
        DataMigrationShareMelodyProjectUiState(
            projectList = projects.map {
                it.toDataMigrationShareMelodyProjectListItemUiState(
                    score = scores[it.id],
                    isChecked = it.id in checkedIds,
                    today = today,
                )
            },
            // 목록에서 사라진 프로젝트가 선택에 남아 있으면 보내는 수가 실제와 어긋난다.
            checkedProjectIdList = checkedIds.filter { id -> projects.any { it.id == id } },
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DataMigrationShareMelodyProjectUiState(),
    )

    private val intents = Channel<DataMigrationShareMelodyProjectIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: DataMigrationShareMelodyProjectIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: DataMigrationShareMelodyProjectIntent) {
        when (intent) {
            is DataMigrationShareMelodyProjectIntent.OnShowProject -> loadScore(intent.projectId)
            is DataMigrationShareMelodyProjectIntent.OnClickProjectItem -> checkItem(intent.projectId)
            is DataMigrationShareMelodyProjectIntent.OnDragSelectItems ->
                checkedProjectIdList.update { intent.checkedIds.toList() }
            DataMigrationShareMelodyProjectIntent.OnClickSelectAll -> selectAll()
            DataMigrationShareMelodyProjectIntent.OnClickClearCheckedList ->
                checkedProjectIdList.update { emptyList() }
        }
    }

    private fun loadScore(projectId: Int) {
        if (!requestedScoreIds.add(projectId)) return
        viewModelScope.launch {
            val score = fetchMelodyProjectFlowUseCase(projectId).first()?.score ?: return@launch
            scores.update { it + (projectId to score) }
        }
    }

    private fun checkItem(projectId: Int) {
        checkedProjectIdList.update { if (projectId in it) it - projectId else it + projectId }
    }

    private fun selectAll() {
        val allIds = projectListFlow.value.map { it.id }
        checkedProjectIdList.update { if (it.size == allIds.size) emptyList() else allIds }
    }
}
