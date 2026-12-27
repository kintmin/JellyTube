package com.kintmin.presentation.ui.ear_training.custom_practice_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.rule.questionsAsking
import com.kintmin.domain.ear_training.usecase.FetchCustomPracticeListFlowUseCase
import com.kintmin.domain.ear_training.usecase.SaveCustomPracticeUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.navigation.CustomPracticeEditScreenRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

class CustomPracticeEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val fetchCustomPracticeListFlowUseCase: FetchCustomPracticeListFlowUseCase,
    private val saveCustomPracticeUseCase: SaveCustomPracticeUseCase,
) : ViewModel() {

    private val editedAtMillis: Long? = savedStateHandle.toRoute<CustomPracticeEditScreenRoute>().createdAtMillis

    /** 저장할 때 정하면 두 번 눌렀을 때 연습이 두 개 생긴다. */
    private val createdAtMillis: Long = editedAtMillis ?: Clock.System.now().toEpochMilliseconds()

    private val _uiState = MutableStateFlow(CustomPracticeEditUiState(isNew = editedAtMillis == null))
    val uiState: StateFlow<CustomPracticeEditUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<CustomPracticeEditEvent>(Channel.BUFFERED)
    val eventFlow: Flow<CustomPracticeEditEvent> = eventChannel.receiveAsFlow()

    private val intents = Channel<CustomPracticeEditIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        loadDraft()
    }

    fun sendIntent(intent: CustomPracticeEditIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: CustomPracticeEditIntent) {
        when (intent) {
            is CustomPracticeEditIntent.OnChangeName -> updateDraft { it.copy(name = intent.name) }
            is CustomPracticeEditIntent.OnSelectKind -> updateDraft { it.copy(kind = intent.kind) }
            is CustomPracticeEditIntent.OnToggleSound -> updateDraft {
                val names = if (intent.name in it.names) it.names - intent.name else it.names + intent.name
                it.copy(namesByKind = it.namesByKind + (it.kind to names))
            }

            is CustomPracticeEditIntent.OnSelectLevel -> updateDraft { it.copy(level = intent.level) }
            is CustomPracticeEditIntent.OnSelectListenLimit -> updateDraft { it.copy(listenLimit = intent.limit) }
            is CustomPracticeEditIntent.OnSelectQuestionCount -> updateDraft { it.copy(questionCount = intent.count) }
            CustomPracticeEditIntent.OnClickSave -> save()
        }
    }

    private fun loadDraft() {
        viewModelScope.launch {
            val practices = fetchCustomPracticeListFlowUseCase().first()
            val draft = practices.find { it.createdAtMillis == editedAtMillis }?.let(CustomPracticeDraft::of)
                ?: CustomPracticeDraft.initial(existingNames = practices.map { it.name })
            _uiState.update { it.copy(initial = draft, draft = draft) }
        }
    }

    private fun updateDraft(transform: (CustomPracticeDraft) -> CustomPracticeDraft) =
        _uiState.update { it.copy(draft = it.draft?.let(transform)) }

    private fun save() {
        val draft = _uiState.value.draft?.takeIf { it.canSave } ?: return
        val questions = draft.kind.questionsAsking(draft.names, draft.level) ?: return
        val practice = CustomPractice(createdAtMillis, draft.name.trim(), questions, draft.listenLimit, draft.questionCount)
        viewModelScope.launch {
            saveCustomPracticeUseCase(practice)
                .onSuccess { eventChannel.send(CustomPracticeEditEvent.NavigateToBack) }
                .onFailure {
                    eventChannel.send(
                        CustomPracticeEditEvent.ShowToast("연습을 저장하지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                    )
                }
        }
    }
}
