package com.kintmin.presentation.ui.ear_training.custom_practice_list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.usecase.DeleteCustomPracticeUseCase
import com.kintmin.domain.ear_training.usecase.FetchCustomPracticeListFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomPracticeListViewModel(
    fetchCustomPracticeListFlowUseCase: FetchCustomPracticeListFlowUseCase,
    private val deleteCustomPracticeUseCase: DeleteCustomPracticeUseCase,
) : ViewModel() {

    private val practiceToDelete = MutableStateFlow<CustomPractice?>(null)

    val uiState: StateFlow<CustomPracticeListUiState> = combine(
        fetchCustomPracticeListFlowUseCase(),
        practiceToDelete,
        ::CustomPracticeListUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomPracticeListUiState())

    private val eventChannel = Channel<CustomPracticeListEvent>(Channel.BUFFERED)
    val eventFlow: Flow<CustomPracticeListEvent> = eventChannel.receiveAsFlow()

    private val intents = Channel<CustomPracticeListIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: CustomPracticeListIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: CustomPracticeListIntent) {
        when (intent) {
            is CustomPracticeListIntent.OnClickDelete -> practiceToDelete.value = intent.practice
            CustomPracticeListIntent.OnConfirmDelete -> delete()
            CustomPracticeListIntent.OnDismissDeleteDialog -> practiceToDelete.value = null
        }
    }

    private fun delete() {
        val practice = practiceToDelete.value ?: return
        practiceToDelete.value = null
        viewModelScope.launch {
            deleteCustomPracticeUseCase(practice.createdAtMillis)
                .onFailure { eventChannel.send(CustomPracticeListEvent.ShowToast("연습을 삭제하지 못했습니다.")) }
        }
    }
}
