package com.kintmin.presentation.ui.data_migration_share_audio

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.designsystem.component.BottomActionBar
import com.kintmin.presentation.designsystem.component.BottomActionButton
import com.kintmin.presentation.designsystem.component.text_field.CollapsibleSearchField
import com.kintmin.presentation.designsystem.component.text_field.FloatingSearchFieldHeight
import com.kintmin.presentation.designsystem.component.text_field.SearchToggleButton
import com.kintmin.presentation.designsystem.component.top_app_bar.SelectionTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.gesture.dragToSelect
import com.kintmin.presentation.ui.data_migration_share_audio.list.DataMigrationShareAudioListItemView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DataMigrationShareAudioScreen(
    navigateToBack: () -> Unit,
    navigateToSend: (audioMediaIdList: List<Int>) -> Unit,
) {
    val viewModel = koinViewModel<DataMigrationShareAudioViewModel>()
    val uiState by viewModel.uiState.collectAsState()

    DataMigrationShareAudioScreen(
        uiState = uiState,
        navigateToBack = navigateToBack,
        onClickSend = { navigateToSend(uiState.checkedAudioMediaIdList) },
        sendIntent = viewModel::sendIntent,
    )
}

@Composable
fun DataMigrationShareAudioScreen(
    uiState: DataMigrationShareAudioUiState,
    navigateToBack: () -> Unit,
    onClickSend: () -> Unit,
    sendIntent: (DataMigrationShareAudioIntent) -> Unit,
) {
    var isSearchFieldVisible by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    fun changeSearchText(text: String) {
        searchText = text
        sendIntent(DataMigrationShareAudioIntent.OnChangeSearchText(text))
    }
    fun closeSearchField() {
        isSearchFieldVisible = false
        changeSearchText("")
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SelectionTopAppBar(
                title = "보낼 곡 선택",
                selectedCount = uiState.checkedCount,
                onClickBack = navigateToBack,
                onClearSelection = { sendIntent(DataMigrationShareAudioIntent.OnClickClearCheckedList) },
                actions = {
                    IconButton(onClick = { sendIntent(DataMigrationShareAudioIntent.OnClickSelectAll) }) {
                        Icon(
                            imageVector = if (uiState.isAllChecked) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
                            contentDescription = if (uiState.isAllChecked) "전체 선택 해제" else "전체 선택",
                        )
                    }
                    SearchToggleButton(
                        isSearchFieldVisible = isSearchFieldVisible,
                        contentDescription = "음원 검색",
                        onClick = { if (isSearchFieldVisible) closeSearchField() else isSearchFieldVisible = true },
                    )
                },
            )
        },
        bottomBar = {
            if (!uiState.isSendEnabled) return@Scaffold
            BottomActionBar(modifier = Modifier.imePadding()) {
                BottomActionButton(
                    text = "${uiState.checkedCount}곡 보내기",
                    onClick = onClickSend,
                )
            }
        },
    ) { innerPadding ->
        // 필드가 목록 위에 뜨므로 그만큼 목록 머리를 비워 첫 곡이 가려지지 않게 한다.
        val searchFieldInset by animateDpAsState(
            targetValue = if (isSearchFieldVisible) FloatingSearchFieldHeight else 0.dp,
            label = "searchFieldInset",
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
        ) {
            val listState = rememberLazyListState()
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .dragToSelect(
                        listState = listState,
                        selectableIds = uiState.audioMediaList.map { it.id },
                        // 검색으로 가려진 곡의 선택도 끌기 전 상태로 넘겨야 끈 뒤에 남는다.
                        checkedIds = uiState.checkedAudioMediaIdList.toSet(),
                        onCheckedIdsChange = { sendIntent(DataMigrationShareAudioIntent.OnDragSelectItems(it)) },
                    ),
                state = listState,
                contentPadding = PaddingValues(
                    top = searchFieldInset,
                    bottom = innerPadding.calculateBottomPadding(),
                ),
            ) {
                items(
                    count = uiState.audioMediaList.size,
                    key = { index -> uiState.audioMediaList[index].id },
                ) { index ->
                    val item = uiState.audioMediaList[index]
                    DataMigrationShareAudioListItemView(
                        modifier = Modifier.height(56.dp),
                        data = item,
                        onClick = {
                            sendIntent(DataMigrationShareAudioIntent.OnClickAudioItem(item.id))
                        },
                    )
                }
            }
            CollapsibleSearchField(
                visible = isSearchFieldVisible,
                value = searchText,
                placeholder = "음원 제목 검색",
                onValueChange = ::changeSearchText,
                onClose = ::closeSearchField,
            )
        }
    }
}

@Preview
@Composable
private fun DataMigrationShareAudioScreenPreview() {
    JellyTubeTheme {
        DataMigrationShareAudioScreen(
            uiState = DataMigrationShareAudioUiState.getMock(),
            navigateToBack = {},
            onClickSend = {},
            sendIntent = {},
        )
    }
}
