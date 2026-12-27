package com.kintmin.presentation.ui.setting.backup_restore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.backup.model.BackupFolder
import com.kintmin.domain.backup.model.BackupFolderUnavailableException
import com.kintmin.domain.backup.model.BackupOutcome
import com.kintmin.domain.backup.usecase.BackupNowUseCase
import com.kintmin.domain.backup.usecase.CountUnrestorableAudioMediasUseCase
import com.kintmin.domain.backup.usecase.FetchBackupStatusFlowUseCase
import com.kintmin.domain.backup.usecase.FetchFolderBackupsUseCase
import com.kintmin.domain.backup.usecase.RegisterBackupFolderUseCase
import com.kintmin.presentation.mvi.collectIntents
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class SettingBackupRestoreViewModel(
    fetchBackupStatusFlowUseCase: FetchBackupStatusFlowUseCase,
    private val backupNowUseCase: BackupNowUseCase,
    private val registerBackupFolderUseCase: RegisterBackupFolderUseCase,
    private val fetchFolderBackupsUseCase: FetchFolderBackupsUseCase,
    private val countUnrestorableAudioMediasUseCase: CountUnrestorableAudioMediasUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingBackupRestoreUiState())
    val uiState: StateFlow<SettingBackupRestoreUiState> = _uiState.asStateFlow()

    private val _eventFlow = Channel<SettingBackupRestoreEvent>(Channel.BUFFERED)
    val eventFlow: Flow<SettingBackupRestoreEvent> = _eventFlow.receiveAsFlow()

    /** 마지막으로 센 것만 반영한다. 폴더를 바꾸기 전에 시작한 목록이 늦게 끝나면 옛 폴더를 가리킨다. */
    private var findJob: Job? = null

    init {
        viewModelScope.launch {
            fetchBackupStatusFlowUseCase().collect { status ->
                _uiState.update {
                    it.copy(
                        folderLabel = status.folder?.label,
                        backupDescription = listOfNotNull(status.toDescription(), status.toSizeText()).joinToString("\n"),
                        isBackupFailing = status.isFailing,
                    )
                }
            }
        }
    }

    private val intents = Channel<SettingBackupRestoreIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SettingBackupRestoreIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SettingBackupRestoreIntent) {
        when (intent) {
            SettingBackupRestoreIntent.OnResume -> refresh()
            SettingBackupRestoreIntent.OnClickBackupNow -> backupNow()
            SettingBackupRestoreIntent.OnClickPickFolder -> send(SettingBackupRestoreEvent.LaunchBackupFolderPicker)
            is SettingBackupRestoreIntent.OnBackupFolderPicked -> registerFolder(BackupFolder(intent.folderId, intent.label))
            SettingBackupRestoreIntent.OnClickRestore -> openRestore()
        }
    }

    /** 곡 수는 기기 안에서 세 금방 오지만, 폴더 읽기는 느릴 수 있어 처음 한 번만 잠깐 기다린다. */
    private fun refresh() {
        val find = findBackups()
        viewModelScope.launch {
            countUnrestorableAudioMediasUseCase().onSuccess { count -> _uiState.update { it.copy(unrestorableCount = count) } }
            if (_uiState.value.isFirstLoadDone) return@launch
            withTimeoutOrNull(FIRST_LOAD_BACKUP_WAIT) { find.join() }
            _uiState.update { it.copy(isFirstLoadDone = true) }
        }
    }

    /** 다시 세는 동안은 앞서 센 것을 그대로 둔다. 잠깐 비웠다 채우면 입구가 깜박인다. */
    private fun findBackups(): Job {
        findJob?.cancel()
        return viewModelScope.launch {
            val entry = fetchFolderBackupsUseCase(nowMillis()).fold(
                onSuccess = { backups ->
                    when (backups.size) {
                        0 -> RestoreEntry.NotFound
                        1 -> RestoreEntry.Single(backups.single().toItem())
                        else -> RestoreEntry.Multiple(backups.size)
                    }
                },
                onFailure = { RestoreEntry.ReadFailed(it.toBackupReadMessage()) },
            )
            _uiState.update { it.copy(restoreEntry = entry) }
        }.also { findJob = it }
    }

    private fun openRestore() {
        when (val entry = _uiState.value.restoreEntry) {
            is RestoreEntry.Single -> send(SettingBackupRestoreEvent.NavigateToRestorePreview(entry.backup.fileName))
            is RestoreEntry.Multiple -> send(SettingBackupRestoreEvent.NavigateToRestoreSelect)
            else -> Unit
        }
    }

    private fun backupNow() {
        if (_uiState.value.isBackingUp) return
        _uiState.update { it.copy(isBackingUp = true) }
        viewModelScope.launch {
            val result = backupNowUseCase(nowMillis())
            _uiState.update { it.copy(isBackingUp = false) }
            send(SettingBackupRestoreEvent.ShowToast(result.toBackupMessage()))
            findBackups()
        }
    }

    private fun registerFolder(folder: BackupFolder) {
        _uiState.update { it.copy(isBackingUp = true) }
        viewModelScope.launch {
            val result = registerBackupFolderUseCase(folder, nowMillis())
            _uiState.update { it.copy(isBackingUp = false) }
            send(SettingBackupRestoreEvent.ShowToast(result.toBackupMessage()))
            findBackups()
        }
    }

    private fun send(event: SettingBackupRestoreEvent) {
        viewModelScope.launch { _eventFlow.send(event) }
    }

    private fun nowMillis() = Clock.System.now().toEpochMilliseconds()

    private fun Result<BackupOutcome>.toBackupMessage(): String = fold(
        onSuccess = { outcome ->
            when (outcome) {
                BackupOutcome.WRITTEN -> "백업했습니다."
                BackupOutcome.SKIPPED_EMPTY -> "음원도 뮤직랩 기록도 음악 만들기 프로젝트도 없어 백업하지 않았습니다. 남아 있던 백업은 그대로 둡니다."
            }
        },
        onFailure = {
            when (it) {
                is BackupFolderUnavailableException -> "백업 폴더에 쓸 수 없습니다."
                else -> "백업하지 못했습니다. 앱 로그에서 원인을 확인할 수 있습니다."
            }
        },
    )

    private companion object {
        // 이보다 짧게 비었다 나타나는 것은 화면 전환에 묻힌다.
        val FIRST_LOAD_BACKUP_WAIT = 500.milliseconds
    }
}
