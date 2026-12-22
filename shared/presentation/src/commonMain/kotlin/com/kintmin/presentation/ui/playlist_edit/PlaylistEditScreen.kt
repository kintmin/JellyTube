package com.kintmin.presentation.ui.playlist_edit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.animation.FocusSpreadOverlay
import com.kintmin.presentation.component.list.rememberListItemFocusState
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.top_app_bar.SelectionTopAppBar
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.gesture.dragToSelect
import com.kintmin.presentation.gesture.reorder.ReorderableItem
import com.kintmin.presentation.gesture.reorder.rememberReorderState
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.picker.rememberImagePicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.playlist_detail.dialog.RemoveAudioMediaFromPlaylistDialog
import com.kintmin.presentation.ui.playlist_edit.dialog.DeleteFullAudioMediaListDialog
import com.kintmin.presentation.ui.playlist_edit.header.PlaylistEditHeaderUiState
import com.kintmin.presentation.ui.playlist_edit.header.PlaylistEditHeaderView
import com.kintmin.presentation.ui.playlist_edit.list.PlaylistEditListEvent
import com.kintmin.presentation.ui.playlist_edit.list.PlaylistEditListIntent
import com.kintmin.presentation.ui.playlist_edit.list.PlaylistEditListItemUiState
import com.kintmin.presentation.ui.playlist_edit.list.PlaylistEditListItemView
import com.kintmin.presentation.ui.playlist_edit.list.PlaylistEditListViewModel
import kotlinx.coroutines.flow.filter
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlaylistEditScreen(
    navigateToBack: () -> Unit,
    navigateToThumbnailEdit: (playlistId: Int) -> Unit,
    focusAudioMediaId: Int? = null,
) {
    val mainViewModel = koinViewModel<PlaylistEditListViewModel>()

    val uiState by mainViewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val imagePicker = rememberImagePicker { imageData ->
        mainViewModel.sendIntent(PlaylistEditListIntent.OnPickPlaylistImage(imageData))
    }

    LaunchedEffect(Unit) {
        mainViewModel.eventFlow.collect { event ->
            when (event) {
                is PlaylistEditListEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    PlaylistEditScreen(
        navigateToBack = navigateToBack,
        onClickPickImage = { imagePicker.launch() },
        onClickEditThumbnail = { navigateToThumbnailEdit(uiState.headerData.id) },
        isBasePlaylist = uiState.headerData.isBasePlaylist,
        headerData = uiState.headerData,
        dataList = uiState.audioMediaList,
        checkedItemCount = uiState.checkedItemCount,
        checkedDeviceCount = uiState.checkedDeviceCount,
        checkedRedownloadableCount = uiState.checkedRedownloadableCount,
        checkedMelodyProjectCount = uiState.checkedMelodyProjectCount,
        focusAudioMediaId = focusAudioMediaId,
        sendIntent = mainViewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistEditScreen(
    navigateToBack: () -> Unit,
    onClickPickImage: () -> Unit,
    onClickEditThumbnail: () -> Unit,
    isBasePlaylist: Boolean,
    headerData: PlaylistEditHeaderUiState,
    dataList: List<PlaylistEditListItemUiState>,
    checkedItemCount: Int,
    checkedDeviceCount: Int = 0,
    checkedRedownloadableCount: Int = checkedItemCount,
    checkedMelodyProjectCount: Int = 0,
    focusAudioMediaId: Int? = null,
    sendIntent: (PlaylistEditListIntent) -> Unit,
) {
    val isSideBySide = isLandscapeWindow()
    val scrollState = rememberLazyListState()
    val reorderState = rememberReorderState(
        listState = scrollState,
        dataList = dataList,
        idOf = { it.id },
    )
    val itemFocus = rememberListItemFocusState(
        listState = scrollState,
        focusId = focusAudioMediaId,
        ids = dataList.map { it.id },
        indexOffset = if (isSideBySide) 0 else 1,
    )

    var isShowDialog by remember { mutableStateOf(false) }
    var isShowRemoveDialog by remember { mutableStateOf(false) }

    DeleteFullAudioMediaListDialog(
        isShow = isShowDialog,
        onDismiss = { isShowDialog = false },
        selectedMediaCount = checkedItemCount,
        deleteAudioMediaList = { sendIntent(PlaylistEditListIntent.OnClickFullDeleteAudioMediaList) },
        deviceCount = checkedDeviceCount,
        redownloadableCount = checkedRedownloadableCount,
        melodyProjectCount = checkedMelodyProjectCount,
        isSecret = headerData.isSecretPlaylist,
    )

    RemoveAudioMediaFromPlaylistDialog(
        showDialog = isShowRemoveDialog,
        onDismiss = { isShowRemoveDialog = false },
        removeFromPlaylist = { sendIntent(PlaylistEditListIntent.OnClickDeleteAudioMediaListInPlaylist) },
        deleteAudioMedia = { sendIntent(PlaylistEditListIntent.OnClickFullDeleteAudioMediaList) },
        selectedMediaCount = checkedItemCount,
        isSecretPlaylist = headerData.isSecretPlaylist,
    )

    val header: @Composable () -> Unit = {
        PlaylistEditHeaderView(
            data = headerData,
            onClickPickImage = onClickPickImage,
            onClickEditThumbnail = onClickEditThumbnail,
            sendIntent = sendIntent,
        )
    }
    val removeAction: @Composable () -> Unit = {
        if (checkedItemCount > 0 && !isBasePlaylist) {
            BottomActionBar {
                BottomActionButton(
                    text = "${checkedItemCount}곡 플레이리스트에서 빼기",
                    onClick = { isShowRemoveDialog = true },
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            SelectionTopAppBar(
                title = "플레이리스트 편집",
                selectedCount = checkedItemCount,
                onClickBack = { navigateToBack() },
                onClearSelection = { sendIntent(PlaylistEditListIntent.OnClickClearCheckedItemList) },
                actions = {
                    if (checkedItemCount > 0) {
                        // 휴지통만 두면 "플레이리스트에서 빼기" 로 읽힐 수 있어 글자로 못 박는다.
                        TextButton(
                            modifier = Modifier.padding(end = 4.dp),
                            colors = JellyTubeButtonColors.destructiveText(),
                            onClick = { isShowDialog = true },
                        ) {
                            Icon(
                                modifier = Modifier.size(20.dp),
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                            )
                            Text(
                                modifier = Modifier.padding(start = 4.dp),
                                text = "파일 삭제",
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isSideBySide) removeAction()
        }
    ) { innerPadding ->
        val list: @Composable (Modifier, Dp) -> Unit = { modifier, bottomPadding ->
            LazyColumn(
                modifier = modifier
                    .dragToSelect(
                        listState = scrollState,
                        selectableIds = reorderState.items.map { it.id },
                        checkedIds = dataList.filter { it.isChecked }.map { it.id }.toSet(),
                        onCheckedIdsChange = { sendIntent(PlaylistEditListIntent.OnDragSelectItems(it)) },
                    ),
                contentPadding = PaddingValues(bottom = bottomPadding),
                state = scrollState,
            ) {
                if (!isSideBySide) {
                    item(
                        key = -headerData.id,
                    ) {
                        header()
                    }
                }

                itemsIndexed(
                    items = reorderState.items,
                    key = { _, item -> item.id },
                ) { _, item ->
                    ReorderableItem(
                        state = reorderState,
                        id = item.id,
                        modifier = Modifier.height(80.dp),
                        onDragEnd = {
                            if (!reorderState.isOrderChanged) return@ReorderableItem
                            reorderState.getDraggingItemIndex()?.let {
                                sendIntent(
                                    PlaylistEditListIntent.ReorderAudioItem(
                                        reorderData = item,
                                        targetData = dataList[it]
                                    ),
                                )
                            }
                        },
                    ) { dragHandleModifier ->
                        PlaylistEditListItemView(
                            data = item,
                            modifier = Modifier.fillMaxSize(),
                            sendIntent = sendIntent,
                            dragHandleModifier = dragHandleModifier,
                        )
                        if (itemFocus.highlightedId == item.id) {
                            FocusSpreadOverlay(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clipToBounds(),
                                progress = itemFocus.progress,
                            )
                        }
                    }
                }
            }
        }

        if (isSideBySide) {
            val layoutDirection = LocalLayoutDirection.current
            // 옆으로 선 내비게이션 바가 행 끝의 순서 손잡이를 덮지 않게 양옆을 비킨다.
            val sidePadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(sidePadding)
                    // 아래 버튼이 내비게이션 바 폭을 한 번 더 비켜 가운데에서 밀려나지 않게 한다.
                    .consumeWindowInsets(sidePadding),
            ) {
                Column(
                    modifier = Modifier
                        .width(SideColumnWidth)
                        .fillMaxHeight()
                        // 가로에서 키보드가 올라오면 입력칸이 그 밑에 깔리므로 남는 높이 안으로 끌어 올린다.
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                ) {
                    header()
                }
                // 버튼은 목록 위에 띄운다. 마지막 곡이 버튼 밑에서 끌려 나오게 그 높이만큼 끝을 비운다.
                var removeActionHeight by remember { mutableIntStateOf(0) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    // 버튼이 없을 때도 마지막 곡이 아래 제스처 바에 깔리지 않게 한다.
                    list(
                        Modifier.fillMaxSize(),
                        maxOf(
                            with(LocalDensity.current) { removeActionHeight.toDp() },
                            innerPadding.calculateBottomPadding(),
                        ),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .onSizeChanged { removeActionHeight = it.height },
                    ) {
                        removeAction()
                    }
                }
            }
            return@Scaffold
        }

        list(
            Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            innerPadding.calculateBottomPadding(),
        )
    }
}

@Preview
@Composable
fun PlaylistEditScreenPreview() {
    JellyTubeTheme {
        PlaylistEditScreen(
            navigateToBack = {},
            onClickPickImage = {},
            onClickEditThumbnail = {},
            isBasePlaylist = false,
            headerData = PlaylistEditHeaderUiState.getMock(),
            dataList = PlaylistEditListItemUiState.getMockList(),
            checkedItemCount = PlaylistEditListItemUiState.getMockList().count { it.isChecked },
            sendIntent = {},
        )
    }
}

