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
    /** 읽어 봤지만 읽을 수 없는 악보는 null 로 담는다. */
    private val scores = MutableStateFlow<Map<Int, MelodyScore?>>(emptyMap())

    private val projectListFlow: StateFlow<List<MelodyProjectSummary>> = fetchMelodyProjectsFlowUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<DataMigrationShareMelodyProjectUiState> = combine(
        projectListFlow,
        checkedProjectIdList,
        scores,
    ) { projects, checkedIds, scores ->
        val today = todayLocalDate()
        fun isUnreadable(id: Int) = id in scores && scores[id] == null
        // 사라졌거나 읽을 수 없는 프로젝트가 선택에 남아 있으면 보내는 수가 실제와 어긋난다.
        val sendableIds = checkedIds.filter { id -> projects.any { it.id == id } && !isUnreadable(id) }
        DataMigrationShareMelodyProjectUiState(
            projectList = projects.map {
                it.toDataMigrationShareMelodyProjectListItemUiState(
                    score = scores[it.id],
                    isUnreadable = isUnreadable(it.id),
                    isChecked = it.id in sendableIds,
                    today = today,
                )
            },
            checkedProjectIdList = sendableIds,
            isCheckedRead = sendableIds.all { it in scores },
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
            is DataMigrationShareMelodyProjectIntent.OnDragSelectItems -> check(intent.checkedIds.toList())
            DataMigrationShareMelodyProjectIntent.OnClickSelectAll -> selectAll()
            DataMigrationShareMelodyProjectIntent.OnClickClearCheckedList ->
                checkedProjectIdList.update { emptyList() }
        }
    }

    private fun loadScore(projectId: Int) {
        if (!requestedScoreIds.add(projectId)) return
        viewModelScope.launch {
            val score = fetchMelodyProjectFlowUseCase(projectId).first()?.score
            scores.update { it + (projectId to score) }
        }
    }

    private fun check(projectIds: List<Int>) {
        checkedProjectIdList.value = projectIds
        projectIds.forEach(::loadScore)
    }

    private fun checkItem(projectId: Int) {
        val checkedIds = checkedProjectIdList.value
        check(if (projectId in checkedIds) checkedIds - projectId else checkedIds + projectId)
    }

    private fun selectAll() {
        val state = uiState.value
        check(if (state.isAllChecked) emptyList() else state.selectableIdList)
    }
}
