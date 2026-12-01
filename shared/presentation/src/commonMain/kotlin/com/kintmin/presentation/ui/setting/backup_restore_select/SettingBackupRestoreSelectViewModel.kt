package com.kintmin.presentation.ui.setting.backup_restore_select

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.backup.usecase.FetchFolderBackupsUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.setting.backup_restore.toBackupReadMessage
import com.kintmin.presentation.ui.setting.backup_restore.toItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

class SettingBackupRestoreSelectViewModel(
    private val fetchFolderBackupsUseCase: FetchFolderBackupsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<SettingBackupRestoreSelectUiState>(SettingBackupRestoreSelectUiState.Finding)
    val uiState: StateFlow<SettingBackupRestoreSelectUiState> = _uiState.asStateFlow()

    private val _eventFlow = Channel<SettingBackupRestoreSelectEvent>(Channel.BUFFERED)
    val eventFlow: Flow<SettingBackupRestoreSelectEvent> = _eventFlow.receiveAsFlow()

    private var findJob: Job? = null

    private val intents = Channel<SettingBackupRestoreSelectIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SettingBackupRestoreSelectIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SettingBackupRestoreSelectIntent) {
        when (intent) {
            SettingBackupRestoreSelectIntent.OnResume -> findBackups()
            is SettingBackupRestoreSelectIntent.OnClickBackup -> viewModelScope.launch {
                _eventFlow.send(SettingBackupRestoreSelectEvent.NavigateToRestorePreview(intent.fileName))
            }
        }
    }

    /** 다시 찾는 동안은 앞서 찾은 목록을 그대로 둔다. 비웠다 채우면 목록이 깜박인다. */
    private fun findBackups() {
        findJob?.cancel()
        findJob = viewModelScope.launch {
            _uiState.value = fetchFolderBackupsUseCase(Clock.System.now().toEpochMilliseconds()).fold(
                onSuccess = { backups -> SettingBackupRestoreSelectUiState.Loaded(backups.map { it.toItem() }) },
                onFailure = { SettingBackupRestoreSelectUiState.Failed(it.toBackupReadMessage()) },
            )
        }
    }
}
