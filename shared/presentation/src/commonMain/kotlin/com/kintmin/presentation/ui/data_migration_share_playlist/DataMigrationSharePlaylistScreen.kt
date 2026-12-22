package com.kintmin.presentation.ui.data_migration_share_playlist

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.BottomActionBar
import com.kintmin.presentation.designsystem.component.BottomActionButton
import com.kintmin.presentation.designsystem.component.list.EmptyStateView
import com.kintmin.presentation.designsystem.component.top_app_bar.SelectionTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.gesture.dragToSelect
import com.kintmin.presentation.ui.data_migration_share_playlist.list.DataMigrationSharePlaylistListItemView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DataMigrationSharePlaylistScreen(
    navigateToBack: () -> Unit,
    navigateToSend: (playlistIdList: List<Int>) -> Unit,
) {
    val viewModel = koinViewModel<DataMigrationSharePlaylistViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    DataMigrationSharePlaylistScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        onClickSend = { navigateToSend(uiState.checkedPlaylistIdList) },
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun DataMigrationSharePlaylistScreen(
    uiState: DataMigrationSharePlaylistUiState,
    navigateToBack: () -> Unit,
    onClickSend: () -> Unit,
    sendIntent: (DataMigrationSharePlaylistIntent) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SelectionTopAppBar(
                title = "보낼 플레이리스트 선택",
                selectedCount = uiState.checkedCount,
                onClickBack = navigateToBack,
                onClearSelection = {
                    sendIntent(DataMigrationSharePlaylistIntent.OnClickClearCheckedList)
                },
                selectedUnit = "개",
                actions = {
                    IconButton(
                        onClick = { sendIntent(DataMigrationSharePlaylistIntent.OnClickSelectAll) },
                    ) {
                        Icon(
                            imageVector = if (uiState.isAllChecked) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                            contentDescription = if (uiState.isAllChecked) "전체 선택 해제" else "전체 선택",
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!uiState.isSendEnabled) return@Scaffold
            BottomActionBar {
                BottomActionButton(
                    text = "${uiState.checkedCount}개 플레이리스트 보내기",
                    onClick = onClickSend,
                )
            }
        },
    ) { innerPadding ->
        if (uiState.playlistList.isEmpty()) {
            EmptyStateView(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                icon = Icons.Rounded.LibraryMusic,
                title = "보낼 플레이리스트가 없습니다",
                description = "곡을 담은 플레이리스트만 보낼 수 있습니다",
            )
            return@Scaffold
        }
        val listState = rememberLazyListState()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .dragToSelect(
                    listState = listState,
                    selectableIds = uiState.playlistList.map { it.id },
                    checkedIds = uiState.checkedPlaylistIdList.toSet(),
                    onCheckedIdsChange = { sendIntent(DataMigrationSharePlaylistIntent.OnDragSelectItems(it)) },
                ),
            state = listState,
            contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding()),
        ) {
            items(
                count = uiState.playlistList.size,
                key = { index -> uiState.playlistList[index].id },
            ) { index ->
                val item = uiState.playlistList[index]
                DataMigrationSharePlaylistListItemView(
                    modifier = Modifier.height(56.dp),
                    data = item,
                    onClick = {
                        sendIntent(DataMigrationSharePlaylistIntent.OnClickPlaylistItem(item.id))
                    },
                )
            }
        }
    }
}

@Preview
@Composable
private fun DataMigrationSharePlaylistScreenPreview() {
    JellyTubeTheme {
        DataMigrationSharePlaylistScreen(
            uiState = DataMigrationSharePlaylistUiState.getMock(),
            navigateToBack = {},
            onClickSend = {},
            sendIntent = {},
        )
    }
}
