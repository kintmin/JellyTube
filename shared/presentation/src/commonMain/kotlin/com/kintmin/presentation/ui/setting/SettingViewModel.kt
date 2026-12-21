package com.kintmin.presentation.ui.setting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.app_update.usecase.CheckAppUpdateUseCase
import com.kintmin.domain.app_update.usecase.CheckStoreUpdateUseCase
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.audio_track.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.audio_track.usecase.UpdateShouldInsertAtTopOnDownloadUseCase
import com.kintmin.domain.backup.model.BackupFolder
import com.kintmin.domain.backup.model.BackupOutcome
import com.kintmin.domain.backup.usecase.FetchBackupStatusFlowUseCase
import com.kintmin.domain.backup.usecase.RegisterBackupFolderUseCase
import com.kintmin.domain.step_count.usecase.FetchIsStepEnabledFlowUseCase
import com.kintmin.domain.step_count.usecase.UpdateIsStepEnabledUseCase
import com.kintmin.domain.user.usecase.FetchUserIdUseCase
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.background_work.StartAnomalyDataCheck
import com.kintmin.presentation.port.sensor.StepMeasurementController
import com.kintmin.presentation.ui.setting.backup_restore.isWarning
import com.kintmin.presentation.ui.setting.backup_restore.toDescription
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock

class SettingViewModel constructor(
    fetchIsStepEnabledFlowUseCase: FetchIsStepEnabledFlowUseCase,
    fetchUserIdUseCase: FetchUserIdUseCase,
    fetchShouldInsertAtTopOnDownloadFlowUseCase: FetchShouldInsertAtTopOnDownloadFlowUseCase,
    private val fetchBackupStatusFlowUseCase: FetchBackupStatusFlowUseCase,
    private val registerBackupFolderUseCase: RegisterBackupFolderUseCase,
    private val updateIsStepEnabledUseCase: UpdateIsStepEnabledUseCase,
    private val updateShouldInsertAtTopOnDownloadUseCase: UpdateShouldInsertAtTopOnDownloadUseCase,
    private val executeAnomalyDataCheck: StartAnomalyDataCheck,
    private val stepMeasurementController: StepMeasurementController,
    private val checkAppUpdateUseCase: CheckAppUpdateUseCase,
    private val checkStoreUpdateUseCase: CheckStoreUpdateUseCase,
    private val notificationNotice: NotificationNotice,
) : ViewModel() {

    private val deviceId = MutableStateFlow<String?>(null)
    private val isCheckingAppUpdate = MutableStateFlow(false)
    private val eventChannel = Channel<SettingEvent>(Channel.BUFFERED)
    val eventFlow: Flow<SettingEvent> = eventChannel.receiveAsFlow()

    private val isStepEnabledFlow = fetchIsStepEnabledFlowUseCase()

    val uiState: StateFlow<SettingUiState> = isStepEnabledFlow.combine(deviceId) { isStepEnabled, id ->
        SettingUiState(isStepEnabled = isStepEnabled, deviceId = id)
    }.combine(fetchBackupStatusFlowUseCase()) { state, backupStatus ->
        state.copy(backupDescription = backupStatus.toDescription(), isBackupWarning = backupStatus.isWarning)
    }.combine(isCheckingAppUpdate) { state, isChecking ->
        state.copy(isCheckingAppUpdate = isChecking)
    }.combine(fetchShouldInsertAtTopOnDownloadFlowUseCase()) { state, shouldInsertAtTop ->
        state.copy(shouldInsertAtTopOnDownload = shouldInsertAtTop)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SettingUiState(),
    )

    init {
        viewModelScope.launch { deviceId.value = fetchUserIdUseCase().getOrNull() }
    }

    private val intents = Channel<SettingIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SettingIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SettingIntent) {
        when (intent) {
            SettingIntent.OnInit -> Unit
            SettingIntent.OnClickStepTile -> {
                viewModelScope.launch {
                    eventChannel.send(SettingEvent.NavigateToStepScreen)
                }
            }
            SettingIntent.OnClickBackupRestoreTile -> {
                viewModelScope.launch {
                    val hasFolder = fetchBackupStatusFlowUseCase().first().folder != null
                    eventChannel.send(
                        if (hasFolder) {
                            SettingEvent.NavigateToBackupRestoreScreen
                        } else {
                            SettingEvent.LaunchBackupFolderPicker
                        },
                    )
                }
            }
            is SettingIntent.OnBackupFolderPicked -> registerBackupFolder(BackupFolder(intent.folderId, intent.label))
            SettingIntent.OnClickAnomalyDataCheckTile -> {
                viewModelScope.launch {
                    val started = executeAnomalyDataCheck()
                    if (started) notificationNotice.onResultWorkStarted()
                    eventChannel.send(
                        SettingEvent.ShowToast(
                            if (started) "이상 데이터 점검을 시작합니다.\n완료되면 알려 드립니다."
                            else "이상 데이터 점검중입니다.",
                        )
                    )
                }
            }
            SettingIntent.OnClickAppLogTile -> {
                viewModelScope.launch {
                    eventChannel.send(SettingEvent.NavigateToAppLogScreen)
                }
            }
            SettingIntent.OnClickOssLicensesTile -> {
                viewModelScope.launch {
                    eventChannel.send(SettingEvent.NavigateToOssLicensesScreen)
                }
            }
            SettingIntent.OnClickSecretPlaylistGuideTile -> {
                viewModelScope.launch {
                    eventChannel.send(SettingEvent.NavigateToSecretPlaylistGuideScreen)
                }
            }
            SettingIntent.OnClickDeviceIdTile -> {
                val id = deviceId.value ?: return
                viewModelScope.launch {
                    eventChannel.send(SettingEvent.CopyDeviceId(id))
                }
            }
            is SettingIntent.OnClickVersionTile -> checkAppUpdate(intent.currentVersionName)
            is SettingIntent.OnToggleInsertAtTopOnDownload -> viewModelScope.launch {
                updateShouldInsertAtTopOnDownloadUseCase(intent.value)
            }
            is SettingIntent.OnToggleIsStepEnabled -> {
                if (intent.value) {
                    viewModelScope.launch {
                        eventChannel.send(SettingEvent.RequestActivityRecognitionPermission)
                    }
                } else {
                    viewModelScope.launch {
                        updateIsStepEnabledUseCase(false)
                        stepMeasurementController.stop()
                    }
                }
            }
            SettingIntent.OnActivityRecognitionGranted -> {
                updateIsStepEnabled(true)
                stepMeasurementController.start()
            }
            SettingIntent.OnActivityRecognitionDenied -> {
                updateIsStepEnabled(false)
            }
        }
    }

    private fun registerBackupFolder(folder: BackupFolder) {
        viewModelScope.launch {
            val result = registerBackupFolderUseCase(folder, Clock.System.now().toEpochMilliseconds())
            val message = when {
                result.getOrNull() == BackupOutcome.WRITTEN -> "백업했습니다. 이제 하루 한 번 이 폴더에 백업합니다."
                result.isSuccess -> "백업 폴더를 지정했습니다. 음원이 생기면 백업합니다."
                else -> "백업 폴더를 지정했지만 백업하지 못했습니다."
            }
            eventChannel.send(SettingEvent.ShowToast(message))
            eventChannel.send(SettingEvent.NavigateToBackupRestoreScreen)
        }
    }

    private fun updateIsStepEnabled(value: Boolean) {
        viewModelScope.launch {
            updateIsStepEnabledUseCase(value)
        }
    }

    private fun checkAppUpdate(currentVersionName: String) {
        if (isCheckingAppUpdate.value) return
        isCheckingAppUpdate.value = true
        viewModelScope.launch {
            // 스토어에서 받은 앱은 그 스토어가 업데이트한다. 스스로 설치 파일을 받게 하면 Play 정책 위반이다.
            val event = if (EditionFeatures.APP_UPDATE_FROM_GITHUB) {
                checkAppUpdateUseCase(currentVersionName).fold(
                    onSuccess = { release ->
                        if (release == null) SettingEvent.ShowAlreadyLatest else SettingEvent.ShowAppUpdateDialog(release)
                    },
                    onFailure = { SettingEvent.ShowAppUpdateCheckFailed },
                )
            } else {
                checkStoreUpdateUseCase().fold(
                    onSuccess = { update ->
                        if (update == null) SettingEvent.ShowAlreadyLatest else SettingEvent.OpenStoreForUpdate(update.storePageUrl)
                    },
                    onFailure = { SettingEvent.ShowAppUpdateCheckFailed },
                )
            }
            isCheckingAppUpdate.value = false
            eventChannel.send(event)
        }
    }
}

