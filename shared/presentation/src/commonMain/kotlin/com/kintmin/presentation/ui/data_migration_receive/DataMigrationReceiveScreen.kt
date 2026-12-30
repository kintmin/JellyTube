package com.kintmin.presentation.ui.data_migration_receive

import com.kintmin.domain.edition.rule.EditionFeatures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.presentation.component.core.dialog.ConfirmStyle
import com.kintmin.presentation.component.core.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.layout.imeAwareContentWindowInsets
import com.kintmin.presentation.platform.device.requiresLocalNetworkPermission
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.screen.KeepScreenOnEffect
import com.kintmin.presentation.ui.data_migration_receive.view.DataMigrationConfirmView
import com.kintmin.presentation.ui.data_migration_receive.view.DataMigrationConnectView
import com.kintmin.presentation.ui.data_migration_receive.view.DataMigrationResultView
import com.kintmin.presentation.ui.data_migration_receive.view.DataMigrationStageListView
import com.kintmin.presentation.component.core.card.NoticeCard
import com.kintmin.presentation.component.core.card.StepCard
import com.kintmin.presentation.component.core.card.WarningBanner
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DataMigrationReceiveScreen(
    navigateToBack: () -> Unit,
) {
    val viewModel = koinViewModel<DataMigrationReceiveViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                DataMigrationReceiveEvent.NavigateToBack -> navigateToBack()
                is DataMigrationReceiveEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    DataMigrationReceiveScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        sendIntent = viewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataMigrationReceiveScreen(
    uiState: DataMigrationReceiveUiState,
    navigateToBack: () -> Unit,
    sendIntent: (DataMigrationReceiveIntent) -> Unit,
) {
    KeepScreenOnEffect(enabled = uiState.isRunning)

    var isExitDialogVisible by remember { mutableStateOf(false) }
    val onBack = { if (uiState.exitConfirmation != null) isExitDialogVisible = true else navigateToBack() }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = uiState.exitConfirmation != null,
    ) {
        isExitDialogVisible = true
    }
    uiState.exitConfirmation?.let { confirmation ->
        JellyTubeConfirmDialog(
            showDialog = isExitDialogVisible,
            title = confirmation.title(),
            message = confirmation.message(),
            dismissText = confirmation.dismissText(),
            confirmText = "나가기",
            confirmStyle = confirmation.confirmStyle(),
            onDismiss = { isExitDialogVisible = false },
            onConfirm = { sendIntent(DataMigrationReceiveIntent.OnConfirmExit) },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = imeAwareContentWindowInsets,
        topBar = {
            DetailTopAppBar(
                title = "다른 기기에서 데이터 가져오기",
                onClickBack = onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (uiState.isRunning) {
                WarningBanner(
                    title = "화면을 잠그거나 앱을 나가지 마세요",
                    message = "잠그거나 다른 앱으로 가면 전송이 멈춥니다. 멈추면 '다시 시도'로 받은 데까지 이어 받습니다.",
                )
            }

            when (val phase = uiState.phase) {
                is DataMigrationReceivePhase.Confirming -> {
                    DataMigrationStageListView(stages = uiState.stages)
                    DataMigrationConfirmView(
                        phase = phase,
                        isSecretModeEnabled = uiState.isSecretModeEnabled,
                        sendIntent = sendIntent,
                    )
                }
                DataMigrationReceivePhase.Running,
                is DataMigrationReceivePhase.Interrupted,
                is DataMigrationReceivePhase.Finished,
                -> {
                    DataMigrationStageListView(stages = uiState.stages)
                    if (phase != DataMigrationReceivePhase.Running) {
                        DataMigrationResultView(
                            phase = phase,
                            onClickRetry = { sendIntent(DataMigrationReceiveIntent.OnClickRetry) },
                            onClickExit = onBack,
                        )
                    }
                }
                else -> {
                    DataMigrationConnectView(uiState = uiState, sendIntent = sendIntent)
                    NoticeCard(
                        icon = Icons.Rounded.Wifi,
                        title = "같은 Wi-Fi 네트워크 필요",
                        text = "보내는 기기와 이 기기가 같은 Wi-Fi에 연결되어 있어야 합니다." +
                            if (requiresLocalNetworkPermission) " 처음 찾을 때 로컬 네트워크 접근을 허용해 주세요." else "",
                    )
                    StepCard(
                        stepNumber = 1,
                        title = "보내는 기기에서 시작",
                        description = "보내는 기기의 ${EditionFeatures.APP_NAME}에서 가져오기 탭 → 다른 폰과 옮기기를 열고 보낼 것을 고릅니다.",
                    )
                    StepCard(
                        stepNumber = 2,
                        title = "코드 입력 후 받을 방식 정하기",
                        description = "연결되면 무엇이 들어오는지 보여 줍니다. 이름이 겹치는 플레이리스트는 합칠지 따로 만들지 그때 고릅니다.",
                    )
                }
            }
        }
    }
}

private fun DataMigrationExitConfirmation.title(): String = when (this) {
    DataMigrationExitConfirmation.StopRunning -> "가져오기를 중단할까요?"
    DataMigrationExitConfirmation.StopConfirming -> "받지 않고 나갈까요?"
    DataMigrationExitConfirmation.StopInterrupted -> "가져오기를 그만둘까요?"
    is DataMigrationExitConfirmation.LeaveFailures -> "가져오지 못한 곡이 있습니다"
}

private fun DataMigrationExitConfirmation.dismissText(): String = when (this) {
    DataMigrationExitConfirmation.StopRunning -> "계속 받기"
    DataMigrationExitConfirmation.StopConfirming -> "계속 고르기"
    DataMigrationExitConfirmation.StopInterrupted, is DataMigrationExitConfirmation.LeaveFailures -> "취소"
}

private fun DataMigrationExitConfirmation.confirmStyle(): ConfirmStyle = when (this) {
    DataMigrationExitConfirmation.StopRunning,
    DataMigrationExitConfirmation.StopConfirming,
    DataMigrationExitConfirmation.StopInterrupted -> ConfirmStyle.Destructive
    is DataMigrationExitConfirmation.LeaveFailures -> ConfirmStyle.Primary
}

private fun DataMigrationExitConfirmation.message(): String = when (this) {
    DataMigrationExitConfirmation.StopRunning ->
        "아직 받는 중입니다. 나가면 받던 파일을 지우고, 이번 가져오기는 이 기기에 반영되지 않습니다."
    DataMigrationExitConfirmation.StopConfirming ->
        "아직 받기 전입니다. 나가면 보내는 기기에 알려 연결을 풉니다. 보내는 화면이 열려 있으면 같은 코드로 다시 받을 수 있습니다."
    DataMigrationExitConfirmation.StopInterrupted ->
        "나가면 받아 둔 임시 파일을 지웁니다. 나중에 다시 가져오면 처음부터 받습니다."
    is DataMigrationExitConfirmation.LeaveFailures ->
        "온전히 옮기지 못한 것이 ${failedCount}개 있습니다. 나중에 다시 가져오면 빠진 것만 옮길 수 있습니다."
}

@Preview
@Composable
private fun DataMigrationReceiveScreenRunningPreview() {
    JellyTubeTheme {
        DataMigrationReceiveScreen(
            uiState = DataMigrationReceiveUiState.getMock(),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}

@Preview
@Composable
private fun DataMigrationReceiveScreenIdlePreview() {
    JellyTubeTheme {
        DataMigrationReceiveScreen(
            uiState = DataMigrationReceiveUiState(),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}
