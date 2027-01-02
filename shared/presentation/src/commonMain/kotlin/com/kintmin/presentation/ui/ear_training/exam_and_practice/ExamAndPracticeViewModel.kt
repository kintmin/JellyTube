package com.kintmin.presentation.ui.ear_training.exam_and_practice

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

class ExamAndPracticeViewModel(
    fetchCustomPracticeListFlowUseCase: FetchCustomPracticeListFlowUseCase,
    fetchChoiceExamBestFlowUseCase: FetchChoiceExamBestFlowUseCase,
    private val deleteCustomPracticeUseCase: DeleteCustomPracticeUseCase,
) : ViewModel() {

    private val practiceToDelete = MutableStateFlow<CustomPractice?>(null)

    val uiState: StateFlow<ExamAndPracticeUiState> = combine(
        fetchCustomPracticeListFlowUseCase(),
        fetchChoiceExamBestFlowUseCase(),
        practiceToDelete,
        ::ExamAndPracticeUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExamAndPracticeUiState())

    private val eventChannel = Channel<ExamAndPracticeEvent>(Channel.BUFFERED)
    val eventFlow: Flow<ExamAndPracticeEvent> = eventChannel.receiveAsFlow()

    private val intents = Channel<ExamAndPracticeIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: ExamAndPracticeIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ExamAndPracticeIntent) {
        when (intent) {
            is ExamAndPracticeIntent.OnClickDelete -> practiceToDelete.value = intent.practice
            ExamAndPracticeIntent.OnConfirmDelete -> delete()
            ExamAndPracticeIntent.OnDismissDeleteDialog -> practiceToDelete.value = null
        }
    }

    private fun delete() {
        val practice = practiceToDelete.value ?: return
        practiceToDelete.value = null
        viewModelScope.launch {
            deleteCustomPracticeUseCase(practice.createdAtMillis)
                .onFailure { eventChannel.send(ExamAndPracticeEvent.ShowToast("연습을 삭제하지 못했습니다.")) }
        }
    }
}
