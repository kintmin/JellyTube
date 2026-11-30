package com.kintmin.presentation.ui.setting.backup_restore_select

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.DelayedProgressIndicator
import com.kintmin.presentation.ui.common.DetailTopAppBar
import com.kintmin.presentation.ui.common.SectionHeader
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon
import com.kintmin.presentation.ui.setting.section.SettingNoticeCardView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingBackupRestoreSelectScreen(
    navigateToBack: () -> Unit,
    navigateToRestorePreview: (fileName: String) -> Unit,
) {
    val viewModel = koinViewModel<SettingBackupRestoreSelectViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    LifecycleResumeEffect(Unit) {
        viewModel.sendIntent(SettingBackupRestoreSelectIntent.OnResume)
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is SettingBackupRestoreSelectEvent.NavigateToRestorePreview -> navigateToRestorePreview(event.fileName)
            }
        }
    }

    SettingBackupRestoreSelectScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun SettingBackupRestoreSelectScreen(
    uiState: SettingBackupRestoreSelectUiState,
    navigateToBack: () -> Unit,
    sendIntent: (SettingBackupRestoreSelectIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { DetailTopAppBar(title = "복원할 백업 고르기", onClickBack = navigateToBack) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
        ) {
            when (uiState) {
                SettingBackupRestoreSelectUiState.Finding -> Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DelayedProgressIndicator(modifier = Modifier.size(32.dp))
                }
                is SettingBackupRestoreSelectUiState.Failed -> Notice(title = "백업을 읽지 못했습니다", text = uiState.message)
                is SettingBackupRestoreSelectUiState.Loaded -> {
                    if (uiState.backups.isEmpty()) {
                        Notice(
                            title = "폴더에 되돌릴 백업이 없습니다",
                            text = "앱을 다시 설치했다면 백업 위치에서 백업을 저장하던 폴더를 골라 주세요.",
                        )
                        return@Column
                    }
                    SectionHeader(text = "최근 백업부터")
                    uiState.backups.forEach { backup ->
                        SettingItemView(
                            title = backup.title,
                            icon = Icons.Rounded.Restore,
                            description = backup.fileName,
                            onClick = { sendIntent(SettingBackupRestoreSelectIntent.OnClickBackup(backup.fileName)) },
                            trailing = { SettingNavigateIcon(contentDescription = null) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Notice(title: String, text: String) {
    Box(modifier = Modifier.padding(16.dp)) {
        SettingNoticeCardView(icon = Icons.Rounded.Warning, title = title, text = text)
    }
}

@Preview
@Composable
private fun SettingBackupRestoreSelectScreenPreview() {
    JellyTubeTheme {
        SettingBackupRestoreSelectScreen(
            uiState = SettingBackupRestoreSelectUiState.getMock(),
            navigateToBack = {},
            sendIntent = {},
        )
    }
}
