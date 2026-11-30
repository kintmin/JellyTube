package com.kintmin.presentation.ui.setting.backup_restore.view

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.common.SectionHeader
import com.kintmin.presentation.ui.setting.backup_restore.BackupFileItem
import com.kintmin.presentation.ui.setting.backup_restore.RestoreEntry
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon

/** 들어갈 백업이 없으면 누를 수 없게 두고 이유를 설명에 쓴다. 고칠 길은 위의 백업 위치다. */
@Composable
fun RestoreSectionView(
    entry: RestoreEntry,
    hasFolder: Boolean,
    unrestorableCount: Int,
    onClickRestore: () -> Unit,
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
            SettingItemView(
                title = "되돌릴 수 없는 곡 ${unrestorableCount}곡",
                icon = Icons.Rounded.Warning,
                description = "직접 가져온 파일처럼 원본이 유튜브 링크가 아닌 곡입니다. 기기를 바꿀 때는 기기 간 이전으로 옮겨 주세요.",
                onClick = null,
            )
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
            )
        }
    }
}

@Preview
@Composable
private fun RestoreSectionViewNotFoundPreview() {
    JellyTubeTheme {
        Surface {
            RestoreSectionView(entry = RestoreEntry.NotFound, hasFolder = true, unrestorableCount = 0, onClickRestore = {})
        }
    }
}
