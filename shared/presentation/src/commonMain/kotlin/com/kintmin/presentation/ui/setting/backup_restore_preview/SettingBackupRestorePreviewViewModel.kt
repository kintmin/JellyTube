package com.kintmin.presentation.ui.setting.backup_restore_preview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.backup.model.BackupContent
import com.kintmin.domain.backup.model.RestorePreview
import com.kintmin.domain.backup.usecase.PreviewRestoreUseCase
import com.kintmin.domain.backup.usecase.ReadFolderBackupUseCase
import com.kintmin.domain.backup.usecase.RestoreBackupUseCase
import com.kintmin.domain.device.usecase.FetchConnectionStatusUseCase
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationProgress
import com.kintmin.domain.device_transfer.model.MigrationStage
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.presentation.component.list.FailureItem
import com.kintmin.presentation.extension.toText
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.platform.device.isDeviceAudioLibrarySupported
import com.kintmin.presentation.port.background_work.BulkDownloadKeepAlive
import com.kintmin.presentation.port.background_work.BulkDownloadTask
import com.kintmin.presentation.port.background_work.RunningTaskMonitor
import com.kintmin.presentation.ui.setting.backup_restore.toBackupReadMessage
import com.kintmin.presentation.ui.setting.backup_restore.toDateTimeText
import com.kintmin.presentation.ui.setting.backup_restore_preview.navigation.SettingBackupRestorePreviewScreenRoute
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationStageItem
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationStageKind
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationStageStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingBackupRestorePreviewViewModel(
    savedStateHandle: SavedStateHandle,
    private val readFolderBackupUseCase: ReadFolderBackupUseCase,
    private val previewRestoreUseCase: PreviewRestoreUseCase,
    private val restoreBackupUseCase: RestoreBackupUseCase,
    private val fetchConnectionStatusUseCase: FetchConnectionStatusUseCase,
    private val runningTaskMonitor: RunningTaskMonitor,
    private val bulkDownloadKeepAlive: BulkDownloadKeepAlive,
) : ViewModel() {

    private val fileName = savedStateHandle.toRoute<SettingBackupRestorePreviewScreenRoute>().fileName

    private val _uiState = MutableStateFlow(SettingBackupRestorePreviewUiState())
    val uiState: StateFlow<SettingBackupRestorePreviewUiState> = _uiState.asStateFlow()

    private val _eventFlow = Channel<SettingBackupRestorePreviewEvent>(Channel.BUFFERED)
    val eventFlow: Flow<SettingBackupRestorePreviewEvent> = _eventFlow.receiveAsFlow()

    /** 미리보기부터 복원이 끝날 때까지 들고 있다. 다시 시도는 같은 백업으로 한다. */
    private var pendingBackup: BackupContent? = null
    private var runJob: Job? = null

    init {
        viewModelScope.launch { load() }
    }

    private val intents = Channel<SettingBackupRestorePreviewIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SettingBackupRestorePreviewIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SettingBackupRestorePreviewIntent) {
        when (intent) {
            SettingBackupRestorePreviewIntent.OnClickStartRestore -> askDeviceAudioPermission()
            SettingBackupRestorePreviewIntent.OnDeviceAudioPermissionAnswered -> startRestore()
            SettingBackupRestorePreviewIntent.OnConfirmCellularRestore -> run()
            SettingBackupRestorePreviewIntent.OnDismissCellularRestore -> updatePreview { it.copy(askCellular = false) }
            SettingBackupRestorePreviewIntent.OnClickStop -> stop()
            SettingBackupRestorePreviewIntent.OnClickRetry -> run()
            SettingBackupRestorePreviewIntent.OnClickCloseResult -> send(SettingBackupRestorePreviewEvent.NavigateToBackupRestore)
            SettingBackupRestorePreviewIntent.OnConfirmExit -> exit()
        }
    }

    /** 목록을 받은 뒤 화면 밖의 백업이 이 설치의 옛 파일을 지웠을 수 있다. 고르기로 돌아가면 새 목록이 보인다. */
    private suspend fun load() {
        val backup = readFolderBackupUseCase(fileName).getOrElse {
            updateRestore(RestorePhase.ReadFailed(it.toBackupReadMessage()))
            return
        } ?: run {
            updateRestore(RestorePhase.ReadFailed("백업 파일을 찾지 못했습니다. 돌아가서 다시 골라 주세요."))
            return
        }
        previewRestoreUseCase(backup, canLinkDeviceAudio = isDeviceAudioLibrarySupported)
            .onSuccess {
                pendingBackup = backup
                updateRestore(RestorePhase.Preview(it.toItem()))
            }
            .onFailure { updateRestore(RestorePhase.ReadFailed(it.toBackupReadMessage())) }
    }

    private fun askDeviceAudioPermission() {
        val preview = (_uiState.value.restore as? RestorePhase.Preview)?.preview ?: return
        if (preview.deviceAudioCount > 0 || preview.hasMelodyDeviceAudio) {
            send(SettingBackupRestorePreviewEvent.RequestDeviceAudioPermission)
        } else {
            startRestore()
        }
    }

    /** Wi-Fi 가 아니면 막지 않고 한 번 묻는다. 연결 상태를 모르면 묻지 않는다. */
    private fun startRestore() {
        val preview = (_uiState.value.restore as? RestorePhase.Preview)?.preview ?: return
        val isWifi = fetchConnectionStatusUseCase().getOrNull()?.isWifi ?: true
        val mayDownload = preview.redownloadCount > 0 || preview.deviceAudioRedownloadableCount > 0
        if (isWifi || !mayDownload) run() else updatePreview { it.copy(askCellular = true) }
    }

    private fun run() {
        val backup = pendingBackup ?: return
        if (_uiState.value.isRestoring) return
        _uiState.update {
            it.copy(
                restore = RestorePhase.Running,
                stages = SettingBackupRestorePreviewUiState.RESTORE_STAGES.map { kind ->
                    DataMigrationStageItem(kind, DataMigrationStageStatus.PENDING)
                },
            )
        }
        runJob = viewModelScope.launch {
            // 복원 중에 다른 작업이 DB 를 바꾸면 계획이 어긋난다.
            val runningTasks = runningTaskMonitor.runningTasks()
            if (runningTasks.isNotEmpty()) {
                updateRestore(RestorePhase.Blocked(runningTasks))
                return@launch
            }
            bulkDownloadKeepAlive.keepAlive(BulkDownloadTask.BACKUP_RESTORE) {
                restoreBackupUseCase(backup) { progress -> updateStage(progress.toStageItem()) }
            }
                .onSuccess { finish(it) }
                .onFailure { interrupt(failureMessage()) }
        }
    }

    private fun stop() {
        if (!_uiState.value.canStop) return
        viewModelScope.launch {
            runJob?.cancelAndJoin()
            interrupt(cause = null)
        }
    }

    /** 원인을 하나로 짚을 수 있는 것은 연결뿐이다. 나머지는 앱 로그로 보낸다. */
    private fun failureMessage(): String =
        if (fetchConnectionStatusUseCase().getOrNull()?.isConnected == false) {
            "인터넷 연결이 끊겼습니다. 연결한 뒤 다시 시도해 주세요."
        } else {
            "곡을 받다가 문제가 생겼습니다. 계속되면 설정 › 앱 로그 보기에서 원인을 확인할 수 있습니다."
        }

    /** 다시 받기 단계는 실패한 곡도 끝난 곡으로 세며 진행했으므로, 끝나면 실제로 받은 곡 수로 바꾼다. */
    private fun finish(summary: MigrationSummary) {
        val redownloadFailedCount = summary.failures.count { it.reason == MigrationFailureReason.REDOWNLOAD_FAILED }
        _uiState.update { state ->
            state.copy(
                restore = RestorePhase.Finished(
                    newAudioMediaCount = summary.newAudioMediaCount,
                    newPlaylistCount = summary.newPlaylistCount,
                    answeredQuestionCount = pendingBackup?.snapshot?.answeredQuestions?.size ?: 0,
                    melodyProjectCount = summary.newMelodyProjectCount,
                    failures = summary.failures.map { it.toItem() },
                ),
                stages = state.stages.map {
                    if (it.kind == DataMigrationStageKind.REDOWNLOAD && redownloadFailedCount > 0) {
                        it.copy(status = DataMigrationStageStatus.FAILED, doneCount = it.totalCount - redownloadFailedCount)
                    } else {
                        it.copy(status = DataMigrationStageStatus.DONE)
                    }
                },
            )
        }
    }

    private fun interrupt(cause: String?) {
        _uiState.update { state ->
            state.copy(
                restore = RestorePhase.Interrupted(
                    listOfNotNull(cause, "다시 시도하면 받아 둔 곡은 건너뛰고 빠진 곡만 받습니다.").joinToString(" "),
                ),
                stages = state.stages.map {
                    if (it.status == DataMigrationStageStatus.IN_PROGRESS) it.copy(status = DataMigrationStageStatus.FAILED) else it
                },
            )
        }
    }

    /** 받아 둔 곡은 지우지 않는다. 같은 백업으로 다시 복원하면 이어 받는다. */
    private fun exit() {
        viewModelScope.launch {
            runJob?.cancelAndJoin()
            _eventFlow.send(SettingBackupRestorePreviewEvent.NavigateToBack)
        }
    }

    /** 이번 단계보다 앞선 단계는 끝난 것이다. */
    private fun updateStage(item: DataMigrationStageItem) {
        _uiState.update { state ->
            state.copy(
                stages = state.stages.map {
                    when {
                        it.kind == item.kind -> item
                        it.kind.ordinal < item.kind.ordinal -> it.copy(status = DataMigrationStageStatus.DONE)
                        else -> it
                    }
                },
            )
        }
    }

    private fun updateRestore(phase: RestorePhase) {
        _uiState.update { it.copy(restore = phase) }
    }

    private fun updatePreview(transform: (RestorePhase.Preview) -> RestorePhase.Preview) {
        _uiState.update { state ->
            val phase = state.restore as? RestorePhase.Preview ?: return@update state
            state.copy(restore = transform(phase))
        }
    }

    private fun send(event: SettingBackupRestorePreviewEvent) {
        viewModelScope.launch { _eventFlow.send(event) }
    }

    private fun RestorePreview.toItem() = RestorePreviewItem(
        createdAt = createdAtMillis.toDateTimeText(),
        totalCount = totalCount,
        alreadyOnDeviceCount = alreadyOnDeviceCount,
        redownloadCount = redownloadCount,
        deviceAudioCount = deviceAudioCount,
        deviceAudioRedownloadableCount = deviceAudioRedownloadableCount,
        notRestorableCount = notRestorableCount,
        estimatedMegabytes = estimatedDownloadBytes / MEGABYTE,
        answeredQuestionCount = answeredQuestionCount,
        melodyProjectCount = melodyProjectCount,
        hasMelodyDeviceAudio = hasMelodyDeviceAudio,
    )

    private fun MigrationProgress.toStageItem() = DataMigrationStageItem(
        kind = when (stage) {
            MigrationStage.CLEANUP, MigrationStage.PLANNING -> DataMigrationStageKind.PLANNING
            MigrationStage.REDOWNLOAD, MigrationStage.TRANSFER -> DataMigrationStageKind.REDOWNLOAD
            MigrationStage.APPLY -> DataMigrationStageKind.APPLY
        },
        status = DataMigrationStageStatus.IN_PROGRESS,
        doneCount = doneCount,
        totalCount = totalCount,
    )

    private fun MigrationFailure.toItem() = FailureItem(
        audioMediaName = audioMediaName,
        reason = downloadCause?.takeIf { it != DownloadFailureCause.UNKNOWN }?.toText() ?: reason.toText(),
        isRetryable = isRetryable,
    )

    private fun MigrationFailureReason.toText(): String = when (this) {
        MigrationFailureReason.NOT_RESTORABLE -> "원본이 유튜브 링크가 아니라 다시 받을 수 없음"
        MigrationFailureReason.DEVICE_AUDIO_NOT_FOUND -> "이 기기에서 원본 파일을 찾지 못함"
        MigrationFailureReason.REDOWNLOAD_FAILED -> "원본에서 다시 받지 못함"
        MigrationFailureReason.UNSUPPORTED_FORMAT -> "이 기기에서 재생할 수 없는 형식"
        // 되돌리기에는 보내는 기기가 없다. 사유가 공유돼 when 이 요구한다.
        MigrationFailureReason.MISSING_ON_SENDER,
        MigrationFailureReason.TRANSFER_FAILED,
        MigrationFailureReason.MELODY_MATERIAL_MISSING_ON_SENDER,
        MigrationFailureReason.MELODY_MATERIAL_TRANSFER_FAILED,
        MigrationFailureReason.MELODY_SONG_DISCONNECTED,
        -> "전송 실패"
    }

    private companion object {
        const val MEGABYTE = 1_000_000L
    }
}
