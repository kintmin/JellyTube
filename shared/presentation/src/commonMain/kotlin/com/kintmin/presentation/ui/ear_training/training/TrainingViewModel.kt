package com.kintmin.presentation.ui.ear_training.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.usecase.FetchChoiceExamBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchCustomPracticeListFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class TrainingViewModel(
    fetchTrainingFlowUseCase: FetchTrainingFlowUseCase,
    fetchChoiceExamBestFlowUseCase: FetchChoiceExamBestFlowUseCase,
    fetchCustomPracticeListFlowUseCase: FetchCustomPracticeListFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<TrainingUiState> = combine(
        fetchTrainingFlowUseCase(),
        fetchChoiceExamBestFlowUseCase(),
        fetchCustomPracticeListFlowUseCase(),
    ) { training, examBests, practices ->
        TrainingUiState(training.progresses, examBests, practices.size)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TrainingUiState(),
    )
}
