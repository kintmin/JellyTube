package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.usecase.FetchAchievementStatusFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.presentation.ui.ear_training.sea_creature.navigation.SeaCreatureScreenRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class SeaCreatureViewModel(
    savedStateHandle: SavedStateHandle,
    fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    fetchAchievementStatusFlowUseCase: FetchAchievementStatusFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<SeaCreatureUiState> = combine(
        fetchSeaCreatureGrowthFlowUseCase(),
        fetchAchievementStatusFlowUseCase(),
        ::SeaCreatureUiState,
    )
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SeaCreatureUiState(SeaCreatureGrowth(savedStateHandle.toRoute<SeaCreatureScreenRoute>().lengthMillimeters)),
        )
}
