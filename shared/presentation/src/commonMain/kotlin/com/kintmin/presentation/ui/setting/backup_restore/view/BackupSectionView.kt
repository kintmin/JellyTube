package com.kintmin.presentation.ui.setting.backup_restore.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.DelayedProgressIndicator
import com.kintmin.presentation.ui.common.SectionHeader
import com.kintmin.presentation.ui.setting.backup_restore.SettingBackupRestoreUiState
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon
import com.kintmin.presentation.ui.setting.section.SettingNoticeCardView

/** 백업은 매일 저절로 돌아 이 구역의 항목은 보조 동작이다. */
@Composable
fun BackupSectionView(
    uiState: SettingBackupRestoreUiState,
    onClickBackupNow: () -> Unit,
    onClickPickFolder: () -> Unit,
) {
    Column {
        SectionHeader(text = "백업")
        SettingItemView(
            title = "백업 위치",
            icon = Icons.Rounded.Folder,
            description = uiState.folderLabel ?: "아직 고르지 않았습니다",
            isDescriptionWarning = uiState.folderLabel == null,
            onClick = onClickPickFolder,
            enabled = !uiState.isBackingUp,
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
            enabled = uiState.folderLabel != null && !uiState.isBackingUp,
            trailing = if (uiState.isBackingUp) {
                { DelayedProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp) }
            } else {
                null
            },
        )
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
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
