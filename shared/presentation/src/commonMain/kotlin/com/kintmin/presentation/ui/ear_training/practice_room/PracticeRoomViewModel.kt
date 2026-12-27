package com.kintmin.presentation.ui.ear_training.practice_room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.usecase.DeleteCustomPracticeUseCase
import com.kintmin.domain.ear_training.usecase.FetchChoiceExamBestFlowUseCase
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

class PracticeRoomViewModel(
    fetchCustomPracticeListFlowUseCase: FetchCustomPracticeListFlowUseCase,
    fetchChoiceExamBestFlowUseCase: FetchChoiceExamBestFlowUseCase,
    private val deleteCustomPracticeUseCase: DeleteCustomPracticeUseCase,
) : ViewModel() {

    private val practiceToDelete = MutableStateFlow<CustomPractice?>(null)

    val uiState: StateFlow<PracticeRoomUiState> = combine(
        fetchCustomPracticeListFlowUseCase(),
        fetchChoiceExamBestFlowUseCase(),
        practiceToDelete,
        ::PracticeRoomUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PracticeRoomUiState())

    private val eventChannel = Channel<PracticeRoomEvent>(Channel.BUFFERED)
    val eventFlow: Flow<PracticeRoomEvent> = eventChannel.receiveAsFlow()

    private val intents = Channel<PracticeRoomIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PracticeRoomIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: PracticeRoomIntent) {
        when (intent) {
            is PracticeRoomIntent.OnClickDelete -> practiceToDelete.value = intent.practice
            PracticeRoomIntent.OnConfirmDelete -> delete()
            PracticeRoomIntent.OnDismissDeleteDialog -> practiceToDelete.value = null
        }
    }

    private fun delete() {
        val practice = practiceToDelete.value ?: return
        practiceToDelete.value = null
        viewModelScope.launch {
            deleteCustomPracticeUseCase(practice.createdAtMillis)
                .onFailure { eventChannel.send(PracticeRoomEvent.ShowToast("연습을 삭제하지 못했습니다.")) }
        }
    }
}
