package com.kintmin.presentation.ui.setting.backup_restore_preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.designsystem.component.BottomActionBar
import com.kintmin.presentation.designsystem.component.BottomActionButton
import com.kintmin.presentation.designsystem.component.DelayedProgressIndicator
import com.kintmin.presentation.designsystem.component.dialog.ConfirmStyle
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.platform.device.AppPermission
import com.kintmin.presentation.platform.device.rememberPermissionController
import com.kintmin.presentation.platform.screen.KeepScreenOnEffect
import com.kintmin.presentation.ui.setting.backup_restore_preview.view.RestorePreviewView
import com.kintmin.presentation.ui.setting.backup_restore_preview.view.RestoreResultView
import com.kintmin.presentation.ui.data_migration_receive.view.DataMigrationStageRows
import com.kintmin.presentation.designsystem.component.card.NoticeCard
import com.kintmin.presentation.designsystem.component.card.WarningBanner
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingBackupRestorePreviewScreen(
    navigateToBack: () -> Unit,
    navigateToBackupRestore: () -> Unit,
) {
    val viewModel = koinViewModel<SettingBackupRestorePreviewViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val permissionController = rememberPermissionController()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                SettingBackupRestorePreviewEvent.NavigateToBack -> navigateToBack()
                SettingBackupRestorePreviewEvent.NavigateToBackupRestore -> navigateToBackupRestore()
                // 이미 허용돼 있으면 request 가 결과를 부르지 않는다.
                SettingBackupRestorePreviewEvent.RequestDeviceAudioPermission ->
                    if (permissionController.isGranted(AppPermission.DeviceAudio)) {
                        viewModel.sendIntent(SettingBackupRestorePreviewIntent.OnDeviceAudioPermissionAnswered)
                    } else {
                        permissionController.request(listOf(AppPermission.DeviceAudio)) {
                            viewModel.sendIntent(SettingBackupRestorePreviewIntent.OnDeviceAudioPermissionAnswered)
                        }
                    }
            }
        }
    }

    SettingBackupRestorePreviewScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun SettingBackupRestorePreviewScreen(
    uiState: SettingBackupRestorePreviewUiState,
    navigateToBack: () -> Unit,
    sendIntent: (SettingBackupRestorePreviewIntent) -> Unit,
) {
    KeepScreenOnEffect(enabled = uiState.isRestoring)

    var isExitDialogVisible by remember { mutableStateOf(false) }
    val onBack = { if (uiState.exitConfirmation != null) isExitDialogVisible = true else navigateToBack() }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = uiState.exitConfirmation != null,
    ) {
        isExitDialogVisible = true
    }
    if (uiState.exitConfirmation != null) {
        JellyTubeConfirmDialog(
            showDialog = isExitDialogVisible,
            title = "복원을 멈추고 나갈까요?",
            message = "받아 둔 곡은 남겨 두므로 다시 복원하면 이어 받습니다. 지금까지 받은 곡은 아직 보관함에 반영되지 않았습니다.",
            dismissText = "계속 받기",
            confirmText = "멈추고 나가기",
            confirmStyle = ConfirmStyle.Destructive,
            onDismiss = { isExitDialogVisible = false },
            onConfirm = { sendIntent(SettingBackupRestorePreviewIntent.OnConfirmExit) },
        )
    }
    (uiState.restore as? RestorePhase.Preview)?.let { preview ->
        JellyTubeConfirmDialog(
            showDialog = preview.askCellular,
            title = "Wi-Fi에 연결되어 있지 않습니다",
            message = "곡 ${preview.preview.redownloadCount}개를 다시 받아 약 ${preview.preview.estimatedMegabytes} MB의 " +
                "모바일 데이터를 씁니다.",
            confirmText = "모바일 데이터로 복원",
            onDismiss = { sendIntent(SettingBackupRestorePreviewIntent.OnDismissCellularRestore) },
            onConfirm = { sendIntent(SettingBackupRestorePreviewIntent.OnConfirmCellularRestore) },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "백업에서 복원", onClickBack = onBack) },
        bottomBar = { RestoreActionBar(uiState = uiState, sendIntent = sendIntent) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (val phase = uiState.restore) {
                RestorePhase.Loading -> Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    DelayedProgressIndicator(modifier = Modifier.size(32.dp))
                }
                is RestorePhase.ReadFailed -> NoticeCard(
                    icon = Icons.Rounded.Warning,
                    title = "백업을 읽지 못했습니다",
                    text = phase.message,
                )
                is RestorePhase.Preview -> RestorePreviewView(preview = phase.preview)
                is RestorePhase.Blocked -> NoticeCard(
                    icon = Icons.Rounded.Warning,
                    title = "아직 끝나지 않은 작업이 있습니다",
                    text = (listOf("모두 끝난 뒤에 복원할 수 있습니다.") + phase.runningTasks.map { (task, count) -> "${task.label} ${count}건" })
                        .joinToString("\n"),
                )
                RestorePhase.Running -> {
                    WarningBanner(
                        title = "화면을 켜 두세요",
                        message = "앱을 나가면 받기가 멈출 수 있습니다. 멈추면 '다시 시도'로 받아 둔 곡부터 이어 받습니다.",
                    )
                    DataMigrationStageRows(stages = uiState.stages, label = SettingBackupRestorePreviewUiState::restoreStageLabel)
                    Text(
                        text = if (uiState.canStop) {
                            "멈춰도 받아 둔 곡은 남아, 다시 복원하면 이어 받습니다."
                        } else {
                            "보관함에 반영하는 중입니다. 곧 끝납니다."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = JellyTubeTheme.colors.contentMuted,
                    )
                }
                is RestorePhase.Interrupted, is RestorePhase.Finished -> {
                    DataMigrationStageRows(stages = uiState.stages, label = SettingBackupRestorePreviewUiState::restoreStageLabel)
                    RestoreResultView(phase)
                }
            }
            Spacer(Modifier.height(innerPadding.calculateBottomPadding()))
        }
    }
}

@Composable
private fun RestoreActionBar(
    uiState: SettingBackupRestorePreviewUiState,
    sendIntent: (SettingBackupRestorePreviewIntent) -> Unit,
) {
    val (text, intent) = when (uiState.restore) {
        is RestorePhase.Preview -> "복원하기" to SettingBackupRestorePreviewIntent.OnClickStartRestore
        is RestorePhase.Blocked -> "다시 확인" to SettingBackupRestorePreviewIntent.OnClickRetry
        RestorePhase.Running -> if (uiState.canStop) "멈추기" to SettingBackupRestorePreviewIntent.OnClickStop else return
        is RestorePhase.Interrupted -> "다시 시도" to SettingBackupRestorePreviewIntent.OnClickRetry
        is RestorePhase.Finished -> "확인" to SettingBackupRestorePreviewIntent.OnClickCloseResult
        RestorePhase.Loading, is RestorePhase.ReadFailed -> return
    }
    BottomActionBar {
        BottomActionButton(text = text, onClick = { sendIntent(intent) })
    }
}

@Preview
@Composable
private fun SettingBackupRestorePreviewScreenPreview() {
    JellyTubeTheme {
        SettingBackupRestorePreviewScreen(
            uiState = SettingBackupRestorePreviewUiState.getMock(),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun SettingBackupRestorePreviewScreenRunningPreview() {
    JellyTubeTheme {
        SettingBackupRestorePreviewScreen(
            uiState = SettingBackupRestorePreviewUiState.getRunningMock(),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}
