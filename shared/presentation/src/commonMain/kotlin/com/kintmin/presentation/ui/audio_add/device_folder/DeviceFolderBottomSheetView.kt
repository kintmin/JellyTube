package com.kintmin.presentation.ui.audio_add.device_folder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.ui.audio_add.DeviceFolderUiState
import com.kintmin.presentation.ui.common.JellyTubeBottomSheet

@Composable
fun DeviceFolderBottomSheetView(
    folderList: List<DeviceFolderUiState>,
    onSelectFolder: (path: String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
            Text(text = "기기 폴더 등록", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "복사하지 않고 그 자리의 파일을 재생합니다. 새 파일은 같은 폴더를 다시 등록해 들입니다.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn {
            items(items = folderList, key = { it.path }) { folder ->
                ListItem(
                    modifier = Modifier.clickable { onSelectFolder(folder.path) },
                    leadingContent = { Icon(imageVector = Icons.Rounded.Folder, contentDescription = null) },
                    headlineContent = { Text(text = folder.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Text(text = folder.path, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    trailingContent = { Text(text = "${folder.audioCount}곡", style = MaterialTheme.typography.labelLarge) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Preview
@Composable
private fun DeviceFolderBottomSheetViewPreview() {
    JellyTubeTheme {
        DeviceFolderBottomSheetView(
            folderList = listOf(
                DeviceFolderUiState(path = "Music", audioCount = 120),
                DeviceFolderUiState(path = "Music/앨범/봄", audioCount = 12),
                DeviceFolderUiState(path = "Download", audioCount = 3),
            ),
            onSelectFolder = {},
            onDismissRequest = {},
        )
    }
}
