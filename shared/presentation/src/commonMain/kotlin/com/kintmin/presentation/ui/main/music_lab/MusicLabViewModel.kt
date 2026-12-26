package com.kintmin.presentation.ui.main.music_lab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class MusicLabViewModel(
    fetchArcadeBestFlowUseCase: FetchArcadeBestFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<MusicLabUiState> = fetchArcadeBestFlowUseCase()
        .map { bests -> MusicLabUiState(arcadeBest = bests[null]) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MusicLabUiState(),
        )
}
