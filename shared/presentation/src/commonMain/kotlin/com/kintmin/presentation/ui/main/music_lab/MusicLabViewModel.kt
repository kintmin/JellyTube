package com.kintmin.presentation.ui.main.music_lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MusicLabViewModel(
    fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    fetchArcadeBestFlowUseCase: FetchArcadeBestFlowUseCase,
    fetchTrainingFlowUseCase: FetchTrainingFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<MusicLabUiState> = combine(
        fetchSeaCreatureGrowthFlowUseCase(),
        fetchArcadeBestFlowUseCase(),
        fetchTrainingFlowUseCase(),
    ) { growth, bests, training -> MusicLabUiState(growth = growth, arcadeBest = bests[null], training = training) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MusicLabUiState(),
        )
}
