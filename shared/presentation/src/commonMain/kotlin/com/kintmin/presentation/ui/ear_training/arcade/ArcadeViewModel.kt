package com.kintmin.presentation.ui.ear_training.arcade

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ArcadeViewModel(
    fetchArcadeBestFlowUseCase: FetchArcadeBestFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<ArcadeUiState> = fetchArcadeBestFlowUseCase()
        .map { ArcadeUiState(bests = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ArcadeUiState(),
        )
}
