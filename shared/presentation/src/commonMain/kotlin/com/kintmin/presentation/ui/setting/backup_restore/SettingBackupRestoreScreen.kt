package com.kintmin.presentation.ui.setting.backup_restore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kintmin.presentation.platform.rememberBackupFolderPicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.setting.backup_restore.view.BackupSectionView
import com.kintmin.presentation.ui.setting.backup_restore.view.RestoreSectionView
import com.kintmin.presentation.ui.setting.section.SettingNoticeCardView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingBackupRestoreScreen(
    navigateToBack: () -> Unit,
    navigateToRestoreSelect: () -> Unit,
    navigateToRestorePreview: (fileName: String) -> Unit,
) {
    val viewModel = koinViewModel<SettingBackupRestoreViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val folderPicker = rememberBackupFolderPicker { folderId, label ->
        viewModel.sendIntent(SettingBackupRestoreIntent.OnBackupFolderPicked(folderId, label))
    }

    LifecycleResumeEffect(Unit) {
        viewModel.sendIntent(SettingBackupRestoreIntent.OnResume)
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                SettingBackupRestoreEvent.LaunchBackupFolderPicker -> folderPicker.launch()
                is SettingBackupRestoreEvent.ShowToast -> toaster.show(event.message)
                SettingBackupRestoreEvent.NavigateToRestoreSelect -> navigateToRestoreSelect()
                is SettingBackupRestoreEvent.NavigateToRestorePreview -> navigateToRestorePreview(event.fileName)
            }
        }
    }

    SettingBackupRestoreScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun SettingBackupRestoreScreen(
    uiState: SettingBackupRestoreUiState,
    navigateToBack: () -> Unit,
    sendIntent: (SettingBackupRestoreIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "백업 및 복원", onClickBack = navigateToBack) },
    ) { innerPadding ->
        // 처음 한 번은 다 모인 뒤 그린다. 늦게 온 값이 카드를 끼워 넣으면 화면이 밀린다.
        if (!uiState.isFirstLoadDone) return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
        ) {
            BackupSectionView(
                uiState = uiState,
                onClickBackupNow = { sendIntent(SettingBackupRestoreIntent.OnClickBackupNow) },
                onClickPickFolder = { sendIntent(SettingBackupRestoreIntent.OnClickPickFolder) },
            )
            RestoreSectionView(
                entry = uiState.restoreEntry,
                hasFolder = uiState.folderLabel != null,
                onClickRestore = { sendIntent(SettingBackupRestoreIntent.OnClickRestore) },
            )
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingNoticeCardView(
                    icon = Icons.Rounded.Info,
                    title = "하루 한 번 저절로 백업합니다",
                    text = "곡 목록, 재생목록, 가사, 걸음수를 저장합니다. 음원 파일은 싣지 않습니다.",
                )
                if (uiState.unrestorableCount > 0) {
                    SettingNoticeCardView(
                        icon = Icons.Rounded.Warning,
                        title = "백업으로 되돌릴 수 없는 곡 ${uiState.unrestorableCount}곡",
                        text = "직접 가져온 파일처럼 원본이 유튜브 링크가 아닌 곡입니다. 기기를 바꿀 때는 기기 간 이전으로 옮겨 주세요.",
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SettingBackupRestoreScreenPreview() {
    JellyTubeTheme {
        SettingBackupRestoreScreen(
            uiState = SettingBackupRestoreUiState.getMock(),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}
