package com.kintmin.presentation.ui.setting.app_log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.app_log.usecase.FetchAppLogDateListUseCase
import com.kintmin.domain.app_log.usecase.FetchAppLogFileFullPathsUseCase
import com.kintmin.domain.app_log.usecase.FetchAppLogLineListUseCase
import com.kintmin.presentation.mvi.collectIntents
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppLogViewModel constructor(
    private val fetchAppLogDateListUseCase: FetchAppLogDateListUseCase,
    private val fetchAppLogLineListUseCase: FetchAppLogLineListUseCase,
    private val fetchAppLogFileFullPathsUseCase: FetchAppLogFileFullPathsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppLogUiState())
    val uiState = _uiState.asStateFlow()

    private val _eventFlow = Channel<AppLogEvent>(Channel.BUFFERED)
    val eventFlow = _eventFlow.receiveAsFlow()

    private var fullLogLineList: List<AppLogLineUiState> = emptyList()
    private val pageSize = 200

    private val intents = Channel<AppLogIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: AppLogIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: AppLogIntent) {
        when (intent) {
            AppLogIntent.OnInit -> initialize()
            is AppLogIntent.OnClickLogDate -> selectLogDate(intent.date)
            AppLogIntent.OnRequestNextPage -> loadNextPage()
            AppLogIntent.OnClickShare -> viewModelScope.launch {
                _eventFlow.send(AppLogEvent.ShareLogFiles(fetchAppLogFileFullPathsUseCase().getOrElse { emptyList() }))
            }
        }
    }

    private fun initialize() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val logDateList = fetchAppLogDateListUseCase().getOrElse { emptyList() }
            val firstDate = logDateList.firstOrNull()
            _uiState.update {
                it.copy(
                    isLoading = firstDate != null,
                    logDateList = logDateList,
                    selectedLogDate = firstDate,
                )
            }
            firstDate?.let { date -> loadLineList(date) }
        }
    }

    private fun selectLogDate(date: String) {
        if (_uiState.value.selectedLogDate == date) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedLogDate = date,
                    hasNextPage = false,
                    isLoading = true,
                )
            }
            loadLineList(date)
        }
    }

    private suspend fun loadLineList(date: String) {
        fullLogLineList = fetchAppLogLineListUseCase(date).getOrElse { emptyList() }.map(::parseAppLogLine)
        val firstPageLineList = fullLogLineList.take(pageSize)
        _uiState.update {
            it.copy(
                isLoading = false,
                logLineList = firstPageLineList,
                hasNextPage = firstPageLineList.size < fullLogLineList.size,
            )
        }
    }

    private fun loadNextPage() {
        val currentUiState = _uiState.value
        if (currentUiState.isLoading || !currentUiState.hasNextPage) return

        val nextPageEndIndex = (currentUiState.logLineList.size + pageSize).coerceAtMost(fullLogLineList.size)
        val nextPageLineList = fullLogLineList.take(nextPageEndIndex)
        _uiState.update {
            it.copy(
                logLineList = nextPageLineList,
                hasNextPage = nextPageEndIndex < fullLogLineList.size,
            )
        }
    }
}

