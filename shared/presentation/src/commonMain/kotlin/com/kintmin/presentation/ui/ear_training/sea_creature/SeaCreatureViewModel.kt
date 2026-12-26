package com.kintmin.presentation.ui.ear_training.sea_creature

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.presentation.ui.ear_training.sea_creature.navigation.SeaCreatureScreenRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SeaCreatureViewModel(
    savedStateHandle: SavedStateHandle,
    fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
) : ViewModel() {

    val uiState: StateFlow<SeaCreatureUiState> = fetchSeaCreatureGrowthFlowUseCase()
        .map(::SeaCreatureUiState)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SeaCreatureUiState(SeaCreatureGrowth(savedStateHandle.toRoute<SeaCreatureScreenRoute>().lengthMillimeters)),
        )
}
