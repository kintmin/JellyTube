package com.kintmin.presentation.ui.audio_add.import_sheet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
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
import com.kintmin.presentation.component.bottom_sheet.JellyTubeBottomSheet
import com.kintmin.presentation.component.list.SectionHeader
import com.kintmin.presentation.component.bottom_sheet.keepScrollInsideSheet

/**
 * [isDeviceFolderListSupported] 이면 기기 폴더를 골라 그 자리의 파일을 가리키고, 아니면 고른 폴더를
 * 복사로 들인다.
 */
@Composable
fun AudioImportBottomSheetView(
    isDeviceFolderListSupported: Boolean,
    folderList: List<DeviceFolderUiState>,
    onClickPickFiles: () -> Unit,
    onSelectFolder: (path: String) -> Unit,
    onClickPickFolder: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        // 머리말을 Column 으로 감싸면 LazyColumn 이 높이 제약을 잃는다. 같은 리스트에 넣는다.
        LazyColumn(modifier = Modifier.fillMaxWidth().keepScrollInsideSheet()) {
            item(key = "header") {
                Text(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    text = if (isDeviceFolderListSupported) "기기 음악 가져오기" else "음악 가져오기",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            item(key = "pick_files") {
                ListItem(
                    modifier = Modifier.clickable(onClick = onClickPickFiles),
                    leadingContent = { Icon(imageVector = Icons.Rounded.AudioFile, contentDescription = null) },
                    headlineContent = { Text(text = "파일 직접 고르기") },
                    supportingContent = if (isDeviceFolderListSupported) {
                        { Text(text = "Google Drive 등 클라우드의 파일은 복사해서 들입니다") }
                    } else {
                        null
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
            if (!isDeviceFolderListSupported) {
                item(key = "pick_folder") {
                    ListItem(
                        modifier = Modifier.clickable(onClick = onClickPickFolder),
                        leadingContent = { Icon(imageVector = Icons.Rounded.FolderOpen, contentDescription = null) },
                        headlineContent = { Text(text = "폴더째 가져오기") },
                        supportingContent = { Text(text = "폴더 바로 안의 음원을 복사해서 들입니다") },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
                return@LazyColumn
            }
            item(key = "folder_header") {
                SectionHeader(text = "폴더째 등록")
            }
            if (folderList.isEmpty()) {
                item(key = "folder_empty") {
                    Text(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        text = "기기에서 음원을 찾지 못했습니다.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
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
private fun AudioImportBottomSheetViewPreview() {
    JellyTubeTheme {
        AudioImportBottomSheetView(
            isDeviceFolderListSupported = true,
            folderList = listOf(
                DeviceFolderUiState(path = "Music", audioCount = 120),
                DeviceFolderUiState(path = "Music/앨범/봄", audioCount = 12),
                DeviceFolderUiState(path = "Download", audioCount = 3),
            ),
            onClickPickFiles = {},
            onSelectFolder = {},
            onClickPickFolder = {},
            onDismissRequest = {},
        )
    }
}
