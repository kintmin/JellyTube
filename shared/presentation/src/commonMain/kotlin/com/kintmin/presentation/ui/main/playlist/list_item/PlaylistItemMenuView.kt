package com.kintmin.presentation.ui.main.playlist.list_item

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.theme.JellyTubeTheme
import com.kintmin.presentation.theme.contentMuted
import com.kintmin.presentation.theme.destructiveContent
import com.kintmin.presentation.ui.common.JellyTubeDropdownMenu
import com.kintmin.presentation.ui.main.playlist.PlaylistIntent
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState

@Composable
fun PlaylistItemMenuView(
    modifier: Modifier,
    data: PlaylistItemUiState,
    onClickDelete: () -> Unit,
    sendIntent: (PlaylistIntent) -> Unit,
) {
    var isDropDownExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(onClick = { isDropDownExpanded = true }) {
            Icon(
                modifier = Modifier.size(20.dp),
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "더보기",
                tint = contentMuted,
            )
        }

        JellyTubeDropdownMenu(
            expanded = isDropDownExpanded,
            onDismissRequest = { isDropDownExpanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("편집하기") },
                onClick = {
                    isDropDownExpanded = false
                    sendIntent(PlaylistIntent.OnClickModifyPlaylist(data))
                }
            )
            DropdownMenuItem(
                text = { Text("곡 추가하기") },
                onClick = {
                    isDropDownExpanded = false
                    sendIntent(PlaylistIntent.OnClickAddPlaylist(data))
                }
            )
            DropdownMenuItem(
                text = {
                    Text(if (data.isDownloadTarget) "기본 다운로드 플레이리스트" else "기본 다운로드로 지정")
                },
                enabled = !data.isDownloadTarget,
                onClick = {
                    isDropDownExpanded = false
                    sendIntent(PlaylistIntent.OnClickSetDownloadTarget(data))
                }
            )
            DropdownMenuItem(
                text = { Text("삭제하기") },
                colors = MenuDefaults.itemColors(textColor = destructiveContent),
                onClick = {
                    isDropDownExpanded = false
                    onClickDelete()
                }
            )
        }
    }
}

@Preview
@Composable
fun PlaylistItemMenuPreview() {
    JellyTubeTheme {
        PlaylistItemMenuView(
            modifier = Modifier,
            data = PlaylistItemUiState.getMock(),
            onClickDelete = {},
            sendIntent = {},
        )
    }
}
