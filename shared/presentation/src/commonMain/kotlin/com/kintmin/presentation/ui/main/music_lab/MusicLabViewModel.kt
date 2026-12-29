package com.kintmin.presentation.ui.main.music_lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.usecase.FetchAchievementStatusFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MusicLabViewModel(
    fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    fetchAchievementStatusFlowUseCase: FetchAchievementStatusFlowUseCase,
    fetchArcadeBestFlowUseCase: FetchArcadeBestFlowUseCase,
    fetchTrainingFlowUseCase: FetchTrainingFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<MusicLabUiState> = combine(
        fetchSeaCreatureGrowthFlowUseCase(),
        fetchAchievementStatusFlowUseCase(),
        fetchArcadeBestFlowUseCase(),
        fetchTrainingFlowUseCase(),
    ) { growth, achievements, bests, training -> MusicLabUiState(growth, achievements, arcadeBest = bests[null], training) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MusicLabUiState(),
        )

    init {
        // 화면은 첫 구성이 끝나야 구독한다. 그 사이에 쿼리가 돌게 먼저 구독한다.
        viewModelScope.launch { uiState.first { it.growth != null } }
    }
}
