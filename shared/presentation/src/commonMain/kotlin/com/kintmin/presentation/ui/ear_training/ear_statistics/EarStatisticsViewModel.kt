package com.kintmin.presentation.ui.ear_training.ear_statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.usecase.FetchEarStatisticsFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class EarStatisticsViewModel(fetchEarStatisticsFlowUseCase: FetchEarStatisticsFlowUseCase) : ViewModel() {

    private val selectedKind = MutableStateFlow<SoundKind?>(null)

    val uiState: StateFlow<EarStatisticsUiState> = combine(fetchEarStatisticsFlowUseCase(), selectedKind, ::EarStatisticsUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EarStatisticsUiState())

    private val intents = Channel<EarStatisticsIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: EarStatisticsIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: EarStatisticsIntent) {
        when (intent) {
            is EarStatisticsIntent.OnSelectKind -> selectedKind.value = intent.kind
        }
    }
}
