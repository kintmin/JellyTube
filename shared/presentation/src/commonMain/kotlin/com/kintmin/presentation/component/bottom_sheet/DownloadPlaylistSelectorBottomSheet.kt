package com.kintmin.presentation.component.bottom_sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.component.dialog.PlaylistAddDialog
import com.kintmin.presentation.component.core.AccentTextButton
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.designsystem.theme.JellyTubeTheme

/** 새로 만들면 시트를 다시 그리지 않는다. 호출자가 만든 재생목록을 고르고 시트를 닫는다. */
@Composable
fun DownloadPlaylistSelectorBottomSheet(
    playlistList: List<DownloadPlaylistUiState>,
    isSecretModeEnabled: Boolean,
    onSelectPlaylist: (playlistId: Int) -> Unit,
    onDismissRequest: () -> Unit,
    onCreatePlaylist: (title: String, type: PlaylistType) -> Unit,
) {
    var isCreateDialogVisible by remember { mutableStateOf(false) }
    var isCreated by remember { mutableStateOf(false) }
    if (isCreated) return
    // M3 시트는 루트의 imePadding 때문에 위에 띄운 다이얼로그의 키보드를 따라 올라간다. 겹쳐 띄우지 않는다.
    if (isCreateDialogVisible) {
        PlaylistAddDialog(
            showDialog = true,
            onDismiss = { isCreateDialogVisible = false },
            existingNames = playlistList.map { it.name },
            makePlaylist = { title, type ->
                isCreated = true
                onCreatePlaylist(title, type)
            },
            secretNames = playlistList.filter { it.isSecret }.map { it.name }.takeIf { isSecretModeEnabled },
        )
        return
    }
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        // 머리말을 Column 으로 감싸면 LazyColumn 이 높이 제약을 잃는다. 같은 리스트에 넣는다.
        LazyColumn(
            modifier = Modifier.fillMaxWidth().keepScrollInsideSheet(),
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = "받을 플레이리스트",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    AccentTextButton(text = "새로 만들기", onClick = { isCreateDialogVisible = true }, icon = Icons.Rounded.Add)
                }
            }
            val (secretList, generalList) = playlistList.partition { it.isSecret }
            val uncategorized = generalList.firstOrNull { it.isUncategorized }
            val userList = generalList - setOfNotNull(uncategorized)
            // 켜 둔 사람은 대개 비밀 플레이리스트를 찾으러 왔다. 비밀 구역을 위에 둔다.
            if (secretList.isNotEmpty()) {
                item(key = "secret-header") { SectionHeader(text = "비밀 플레이리스트") }
                items(items = secretList, key = { it.id }) { PlaylistRow(it, onSelectPlaylist) }
                item(key = "general-header") { SectionHeader(text = "플레이리스트", showDivider = true) }
            }
            if (userList.isEmpty()) {
                item(key = "empty") {
                    EmptyStateView(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        title = "만든 플레이리스트가 없습니다",
                        description = "플레이리스트를 만들면 받은 곡이 바로 담깁니다",
                        actionText = "새 플레이리스트 만들기",
                        onClickAction = { isCreateDialogVisible = true },
                    )
                }
            } else {
                items(items = userList, key = { it.id }) { PlaylistRow(it, onSelectPlaylist) }
            }
            // 플레이리스트가 아니라 어디에도 담지 않는 선택이라 목록과 떼어 맨 아래에 둔다.
            if (uncategorized != null) {
                item(key = "uncategorized-divider") {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                item(key = uncategorized.id) {
                    PlaylistRow(uncategorized, onSelectPlaylist, leadingIcon = Icons.Rounded.Folder)
                }
            }
        }
    }
}

@Composable
private fun PlaylistRow(
    item: DownloadPlaylistUiState,
    onSelectPlaylist: (playlistId: Int) -> Unit,
    leadingIcon: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            // 짙은 남색 배경은 회색 시트 위에서 탁하게 가라앉는다
            .background(
                if (item.isSelected) JellyTubeTheme.colors.selectedFill else Color.Transparent,
            )
            .selectable(
                selected = item.isSelected,
                role = Role.RadioButton,
                onClick = { onSelectPlaylist(item.id) },
            )
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                modifier = Modifier.padding(end = 16.dp),
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            modifier = Modifier.weight(1f),
            text = item.name,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.isSelected) {
            Icon(
                modifier = Modifier.padding(horizontal = 12.dp),
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview
@Composable
private fun DownloadPlaylistSelectorBottomSheetPreview() {
    JellyTubeTheme {
        DownloadPlaylistSelectorBottomSheet(
            playlistList = listOf(
                DownloadPlaylistUiState(
                    id = 1,
                    name = "미분류",
                    isSelected = true,
                    isSecret = false,
                    isUncategorized = true,
                ),
                DownloadPlaylistUiState(
                    id = 2,
                    name = "운동할 때 듣는 음악",
                    isSelected = false,
                    isSecret = false,
                    isUncategorized = false,
                ),
                DownloadPlaylistUiState(
                    id = 3,
                    name = "출퇴근 플레이리스트",
                    isSelected = false,
                    isSecret = false,
                    isUncategorized = false,
                ),
                DownloadPlaylistUiState(
                    id = 4,
                    name = "혼자 듣는 노래",
                    isSelected = false,
                    isSecret = true,
                    isUncategorized = false,
                ),
            ),
            isSecretModeEnabled = true,
            onSelectPlaylist = {},
            onDismissRequest = {},
            onCreatePlaylist = { _, _ -> },
        )
    }
}
