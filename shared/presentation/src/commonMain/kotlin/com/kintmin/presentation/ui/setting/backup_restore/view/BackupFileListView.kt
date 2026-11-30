package com.kintmin.presentation.ui.setting.backup_restore.view

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.ui.setting.section.SettingItemView
import com.kintmin.presentation.ui.setting.section.SettingNavigateIcon

/** 행이 좌우 여백을 스스로 가지므로 감싸는 쪽이 여백을 주지 않는다. */
@Composable
fun BackupFileListView(
    fileNames: List<String>,
    onClickFile: (String) -> Unit,
) {
    Column {
        Text(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            text = "폴더에 백업이 ${fileNames.size}개 있습니다. 되돌릴 백업을 골라 주세요. 최근 것이 위에 있습니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = contentMuted,
        )
        fileNames.forEach { fileName ->
            SettingItemView(
                title = fileName,
                icon = Icons.Rounded.Restore,
                onClick = { onClickFile(fileName) },
                trailing = { SettingNavigateIcon(contentDescription = null) },
            )
        }
    }
}

@Preview
@Composable
private fun BackupFileListViewPreview() {
    JellyTubeTheme {
        Surface {
            BackupFileListView(
                fileNames = listOf(
                    "JellyTube_20261128_9f1c2d3e-4b5a-4c6d-8e7f-0a1b2c3d4e5f.json.gz",
                    "JellyTube_20261102_1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c5d.json.gz",
                    "jellytube-backup.json.gz",
                ),
                onClickFile = {},
            )
        }
    }
}
