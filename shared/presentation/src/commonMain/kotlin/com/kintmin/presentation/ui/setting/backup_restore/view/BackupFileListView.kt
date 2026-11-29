package com.kintmin.presentation.ui.setting.backup_restore.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kintmin.presentation.theme.JellyTubeTheme

@Composable
fun BackupFileListView(
    fileNames: List<String>,
    onClickFile: (String) -> Unit,
) {
    Column {
        Text(
            text = "폴더에 백업이 ${fileNames.size}개 있습니다. 되돌릴 백업을 골라 주세요. 최근 것이 위에 있습니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        fileNames.forEachIndexed { index, fileName ->
            if (index > 0) HorizontalDivider()
            ListItem(
                headlineContent = { Text(fileName, style = MaterialTheme.typography.bodyMedium) },
                modifier = Modifier.clickable { onClickFile(fileName) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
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
