package com.kintmin.presentation.ui.setting.backup_restore.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.common.DelayedProgressIndicator
import com.kintmin.presentation.ui.common.SectionHeader
import com.kintmin.presentation.ui.setting.backup_restore.SettingBackupRestoreUiState
import com.kintmin.presentation.ui.setting.section.SettingItemTextStart
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon

/** 백업은 매일 저절로 돌아 이 구역의 항목은 보조 동작이다. 화면의 주 동작은 복원 쪽 하나다. */
@Composable
fun BackupSectionView(
    uiState: SettingBackupRestoreUiState,
    onClickBackupNow: () -> Unit,
    onClickPickFolder: () -> Unit,
) {
    val isBusy = uiState.isBackingUp || uiState.isRestoring
    Column {
        SectionHeader(text = "백업")
        SettingItemView(
            title = "백업 위치",
            icon = Icons.Rounded.Folder,
            description = uiState.folderLabel ?: "아직 고르지 않았습니다",
            isDescriptionWarning = uiState.folderLabel == null,
            onClick = onClickPickFolder,
            enabled = !isBusy,
            trailing = {
                SettingNavigateIcon(contentDescription = if (uiState.folderLabel == null) "백업 폴더 고르기" else "백업 폴더 바꾸기")
            },
        )
        SettingItemView(
            title = "지금 백업",
            icon = Icons.Rounded.Backup,
            description = uiState.backupDescription,
            isDescriptionWarning = uiState.isBackupFailing,
            onClick = onClickBackupNow,
            enabled = uiState.folderLabel != null && !isBusy,
            trailing = if (uiState.isBackingUp) {
                { DelayedProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp) }
            } else {
                null
            },
        )
        Column(
            modifier = Modifier.padding(start = SettingItemTextStart, end = 16.dp, top = 4.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "하루 한 번 곡 목록, 재생목록, 가사, 걸음수를 저장합니다. 음원 파일은 싣지 않습니다.",
                style = MaterialTheme.typography.bodyMedium,
                color = contentMuted,
            )
            if (uiState.unrestorableCount > 0) {
                Text(
                    text = "직접 가져온 파일처럼 원본이 유튜브 링크가 아닌 ${uiState.unrestorableCount}곡은 백업으로 되돌릴 수 없습니다. " +
                        "기기를 바꿀 때는 기기 간 이전으로 옮겨 주세요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentMuted,
                )
            }
        }
    }
}

@Preview
@Composable
private fun BackupSectionViewPreview() {
    JellyTubeTheme {
        Surface {
            BackupSectionView(uiState = SettingBackupRestoreUiState.getMock(), onClickBackupNow = {}, onClickPickFolder = {})
        }
    }
}

@Preview
@Composable
private fun BackupSectionViewPickedFolderPreview() {
    JellyTubeTheme {
        Surface {
            BackupSectionView(
                uiState = SettingBackupRestoreUiState.getMock().copy(
                    folderLabel = "iCloud Drive/JellyTube",
                    backupDescription = "백업 폴더에 접근할 수 없습니다. 폴더를 다시 지정하세요",
                    isBackupFailing = true,
                ),
                onClickBackupNow = {},
                onClickPickFolder = {},
            )
        }
    }
}
