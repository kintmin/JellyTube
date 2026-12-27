package com.kintmin.presentation.ui.ear_training.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class TrainingViewModel(
    fetchTrainingFlowUseCase: FetchTrainingFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<TrainingUiState> = fetchTrainingFlowUseCase()
        .map { TrainingUiState(training = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TrainingUiState(),
        )
}
