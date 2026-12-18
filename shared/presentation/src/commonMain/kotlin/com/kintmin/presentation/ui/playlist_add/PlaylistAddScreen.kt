package com.kintmin.presentation.ui.playlist_add

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.kintmin.presentation.designsystem.component.dialog.ConfirmStyle
import com.kintmin.presentation.designsystem.component.dialog.JellyTubeConfirmDialog
import com.kintmin.presentation.designsystem.component.list.EmptyStateView
import com.kintmin.presentation.designsystem.component.text_field.CollapsibleSearchField
import com.kintmin.presentation.designsystem.component.text_field.FloatingSearchFieldHeight
import com.kintmin.presentation.designsystem.component.text_field.SearchToggleButton
import com.kintmin.presentation.designsystem.component.top_app_bar.SelectionTopAppBar
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.gesture.dragToSelect
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.playlist_add.list.PlaylistAddListItemUiState
import com.kintmin.presentation.ui.playlist_add.list.PlaylistAddListItemView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlaylistAddScreen(
    navigateToBack: () -> Unit,
) {
    val mainViewModel = koinViewModel<PlaylistAddViewModel>()

    val uiState by mainViewModel.uiState.collectAsState()
    val toaster = rememberToaster()

    LaunchedEffect(Unit) {
        mainViewModel.eventFlow.collect { event ->
            when (event) {
                PlaylistAddEvent.NavigateToBack -> navigateToBack()
                is PlaylistAddEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    PlaylistAddScreen(
        navigateToBack = navigateToBack,
        playlistName = uiState.playlistName,
        dataList = uiState.audioList,
        checkedItemIds = uiState.checkedItemIds,
        isSecretTarget = uiState.isSecretTarget,
        sendIntent = mainViewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistAddScreen(
    navigateToBack: () -> Unit,
    playlistName: String,
    dataList: List<PlaylistAddListItemUiState>?,
    checkedItemIds: Set<Int>,
    isSecretTarget: Boolean,
    sendIntent: (PlaylistAddIntent) -> Unit,
) {
    val checkedItemCount = checkedItemIds.size
    var showSecretConfirmDialog by rememberSaveable { mutableStateOf(false) }

    JellyTubeConfirmDialog(
        showDialog = showSecretConfirmDialog,
        title = "비밀 플레이리스트에 담기",
        message = "담은 곡은 다른 플레이리스트에서 모두 빠지고 찜도 풀립니다.\n" +
            "비밀에서 다시 빼도 원래 플레이리스트로 돌아가지 않습니다.",
        confirmText = "담기",
        confirmStyle = ConfirmStyle.Destructive,
        onConfirm = { sendIntent(PlaylistAddIntent.OnClickAdd) },
        onDismiss = { showSecretConfirmDialog = false },
    )

    var isSearchFieldVisible by rememberSaveable { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    fun changeSearchText(text: String) {
        searchText = text
        sendIntent(PlaylistAddIntent.OnChangeSearchText(text))
    }
    fun closeSearchField() {
        isSearchFieldVisible = false
        changeSearchText("")
    }
    val listState = rememberLazyListState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SelectionTopAppBar(
                title = "곡 추가",
                // 이름을 제목에 붙이면 길 때 "곡 추가" 가 말줄임에 잘린다.
                subtitle = playlistName,
                selectedCount = checkedItemCount,
                onClickBack = { navigateToBack() },
                onClearSelection = { sendIntent(PlaylistAddIntent.OnClickClearCheckedItemList) },
                actions = {
                    SearchToggleButton(
                        isSearchFieldVisible = isSearchFieldVisible,
                        contentDescription = "곡 검색",
                        onClick = {
                            if (isSearchFieldVisible) closeSearchField() else isSearchFieldVisible = true
                        },
                    )
                },
            )
        },
        bottomBar = {
            if (checkedItemCount > 0) {
                BottomActionBar(modifier = Modifier.imePadding()) {
                    BottomActionButton(
                        text = "${checkedItemCount}곡 추가",
                        onClick = {
                            if (isSecretTarget) showSecretConfirmDialog = true
                            else sendIntent(PlaylistAddIntent.OnClickAdd)
                        },
                    )
                }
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
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (dataList?.isEmpty() == true) {
                    EmptyStateView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = searchFieldInset + 48.dp),
                        icon = if (searchText.isEmpty()) Icons.Rounded.LibraryMusic else Icons.Rounded.SearchOff,
                        title = if (searchText.isEmpty()) "추가할 수 있는 곡이 없습니다" else "검색어와 일치하는 곡이 없습니다",
                        description = if (searchText.isEmpty()) "이미 모든 곡이 이 플레이리스트에 있습니다" else null,
                    )
                }
                val items = dataList.orEmpty()
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .dragToSelect(
                            listState = listState,
                            selectableIds = items.map { it.id },
                            // 검색으로 가려진 곡의 선택도 끌기 전 상태로 넘겨야 끈 뒤에 남는다.
                            checkedIds = checkedItemIds,
                            onCheckedIdsChange = { sendIntent(PlaylistAddIntent.OnDragSelectItems(it)) },
                        ),
                    state = listState,
                    contentPadding = PaddingValues(
                        top = searchFieldInset,
                        bottom = innerPadding.calculateBottomPadding(),
                    ),
                ) {
                    items(
                        count = items.size,
                        key = { index -> items[index].id },
                    ) { index ->
                        PlaylistAddListItemView(
                            modifier = Modifier.height(56.dp),
                            data = items[index],
                            sendIntent = sendIntent,
                        )
                    }
                }
            }
            CollapsibleSearchField(
                visible = isSearchFieldVisible,
                value = searchText,
                placeholder = "곡 이름 검색",
                onValueChange = ::changeSearchText,
                onClose = ::closeSearchField,
            )
        }
    }
}


@Preview
@Composable
fun PlaylistAddScreenPreview() {
    JellyTubeTheme {
        PlaylistAddScreen(
            navigateToBack = {},
            playlistName = "드라이브할 때",
            dataList = PlaylistAddListItemUiState.getMockList(),
            checkedItemIds = PlaylistAddListItemUiState.getMockList().filter { it.isChecked }.map { it.id }.toSet(),
            isSecretTarget = false,
            sendIntent = {},
        )
    }
}
