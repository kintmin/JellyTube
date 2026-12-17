package com.kintmin.presentation.ui.setting.backup_restore

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kintmin.presentation.designsystem.component.top_app_bar.DetailTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.platform.picker.rememberBackupFolderPicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.setting.backup_restore.view.BackupSectionView
import com.kintmin.presentation.ui.setting.backup_restore.view.RestoreSectionView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingBackupRestoreScreen(
    navigateToBack: () -> Unit,
    navigateToRestoreSelect: () -> Unit,
    navigateToRestorePreview: (fileName: String) -> Unit,
    navigateToDataMigrationSync: () -> Unit,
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
        navigateToDataMigrationSync = navigateToDataMigrationSync,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun SettingBackupRestoreScreen(
    uiState: SettingBackupRestoreUiState,
    navigateToBack: () -> Unit,
    navigateToDataMigrationSync: () -> Unit,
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
                unrestorableCount = uiState.unrestorableCount,
                onClickRestore = { sendIntent(SettingBackupRestoreIntent.OnClickRestore) },
                onClickUnrestorable = navigateToDataMigrationSync,
            )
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
            navigateToDataMigrationSync = {},
            sendIntent = {},
        )
    }
}
