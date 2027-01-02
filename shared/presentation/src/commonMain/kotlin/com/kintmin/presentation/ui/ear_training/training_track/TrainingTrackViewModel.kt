package com.kintmin.presentation.ui.ear_training.training_track

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import com.kintmin.presentation.ui.ear_training.training_track.navigation.TrainingTrackScreenRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class TrainingTrackViewModel(
    savedStateHandle: SavedStateHandle,
    fetchTrainingFlowUseCase: FetchTrainingFlowUseCase,
) : ViewModel() {

    private val track = savedStateHandle.toRoute<TrainingTrackScreenRoute>().track

    val uiState: StateFlow<TrainingTrackUiState> = fetchTrainingFlowUseCase()
        .map { TrainingTrackUiState(track, it.progresses) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TrainingTrackUiState(track),
        )
}
