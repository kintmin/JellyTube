package com.kintmin.presentation.ui.setting.backup_restore.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.list.SectionHeader
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.ui.setting.backup_restore.BackupFileItem
import com.kintmin.presentation.ui.setting.backup_restore.RestoreEntry
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon
import com.kintmin.presentation.ui.setting.section.SettingNoticeCardView

/** 들어갈 백업이 없으면 누를 수 없게 두고 이유를 설명에 쓴다. 고칠 길은 위의 백업 위치다. */
@Composable
fun RestoreSectionView(
    entry: RestoreEntry,
    hasFolder: Boolean,
    unrestorableCount: Int,
    onClickRestore: () -> Unit,
    onClickUnrestorable: () -> Unit,
) {
    val description = when (entry) {
        RestoreEntry.Finding -> null
        RestoreEntry.NotFound -> if (hasFolder) {
            "폴더에 되돌릴 백업이 없습니다. 앱을 다시 설치했다면 백업을 저장하던 폴더를 골라 주세요."
        } else {
            "백업 위치를 먼저 골라 주세요."
        }
        is RestoreEntry.ReadFailed -> entry.message
        is RestoreEntry.Single -> entry.backup.title
        is RestoreEntry.Multiple -> "백업 ${entry.count}개 중에서 고릅니다"
    }
    val canOpen = entry is RestoreEntry.Single || entry is RestoreEntry.Multiple
    Column {
        SectionHeader(text = "복원", showDivider = true)
        SettingItemView(
            title = "백업에서 복원",
            icon = Icons.Rounded.Restore,
            description = description,
            isDescriptionWarning = entry is RestoreEntry.ReadFailed,
            onClick = onClickRestore.takeIf { canOpen },
            trailing = if (canOpen) {
                { SettingNavigateIcon(contentDescription = "복원 화면으로 이동") }
            } else {
                null
            },
        )
        if (unrestorableCount > 0) {
            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
                SettingNoticeCardView(
                    icon = Icons.Rounded.Warning,
                    title = "${unrestorableCount}곡은 되돌릴 수 없습니다",
                    text = "직접 가져온 파일처럼 유튜브 원본이 없는 곡입니다.\n기기를 바꿀 때는 기기 간 이전으로 옮겨 주세요.",
                    onClick = onClickUnrestorable,
                )
            }
        }
    }
}

@Preview
@Composable
private fun RestoreSectionViewSinglePreview() {
    JellyTubeTheme {
        Surface {
            RestoreSectionView(
                entry = RestoreEntry.Single(BackupFileItem("JellyTube_20261201_a.json.gz", "2026년 12월 1일 백업")),
                hasFolder = true,
                unrestorableCount = 7,
                onClickRestore = {},
                onClickUnrestorable = {},
            )
        }
    }
}

@Preview
@Composable
private fun RestoreSectionViewNotFoundPreview() {
    JellyTubeTheme {
        Surface {
            RestoreSectionView(entry = RestoreEntry.NotFound, hasFolder = true, unrestorableCount = 0, onClickRestore = {}, onClickUnrestorable = {})
        }
    }
}
