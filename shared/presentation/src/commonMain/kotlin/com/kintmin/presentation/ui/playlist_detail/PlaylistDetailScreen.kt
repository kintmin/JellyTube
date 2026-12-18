package com.kintmin.presentation.ui.playlist_detail

import androidx.compose.animation.core.EaseIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.animation.FocusSpreadOverlay
import com.kintmin.presentation.component.list.rememberListItemFocusState
import com.kintmin.presentation.designsystem.component.text_field.CollapsibleSearchField
import com.kintmin.presentation.designsystem.component.text_field.SearchToggleButton
import com.kintmin.presentation.designsystem.component.top_app_bar.BackNavigationIconButton
import com.kintmin.presentation.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.presentation.designsystem.theme.JellyTubeTheme
import com.kintmin.presentation.designsystem.theme.TopAppBarDetailTitleStyle
import com.kintmin.presentation.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.gesture.reorder.ReorderableItem
import com.kintmin.presentation.gesture.reorder.rememberReorderState
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.screen.ReportFullyDrawnEffect
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeSwitchDialog
import com.kintmin.presentation.ui.player_bar.PlayerBar
import com.kintmin.presentation.ui.player_bar.PlayerBarIntent
import com.kintmin.presentation.ui.player_bar.PlayerBarUiState
import com.kintmin.presentation.ui.player_bar.PlayerBarViewModel
import com.kintmin.presentation.ui.playlist_detail.dialog.AudioUnavailableDialog
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailActionButtonsView
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailHeaderEvent
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailHeaderIntent
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailHeaderUiState
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailHeaderView
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailHeaderViewModel
import com.kintmin.presentation.ui.playlist_detail.header.PlaylistDetailPlaybackTogglesView
import com.kintmin.presentation.ui.playlist_detail.list.PlaylistDetailListEmptyView
import com.kintmin.presentation.ui.playlist_detail.list.PlaylistDetailListEvent
import com.kintmin.presentation.ui.playlist_detail.list.PlaylistDetailListIntent
import com.kintmin.presentation.ui.playlist_detail.list.PlaylistDetailListItemUiState
import com.kintmin.presentation.ui.playlist_detail.list.PlaylistDetailListItemView
import com.kintmin.presentation.ui.playlist_detail.list.PlaylistDetailListViewModel
import kotlin.math.min
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlaylistDetailScreen(
    playlistId: Int,
    navigateToBack: () -> Unit,
    navigateToAddAudioMediaScreen: (playlistId: Int, playlistName: String) -> Unit,
    navigateToPlaylistEditScreen: (playlistId: Int, focusAudioMediaId: Int?) -> Unit,
    navigateToAudioDetailScreen: (audioMediaId: Int) -> Unit,
    navigateToAudioEditScreen: (audioMediaId: Int) -> Unit,
    navigateToPlayerDetail: () -> Unit,
    navigateToListeningMode: () -> Unit,
    focusAudioMediaId: Int? = null,
) {
    val headerViewModel = koinViewModel<PlaylistDetailHeaderViewModel>()
    val listViewModel = koinViewModel<PlaylistDetailListViewModel>()
    val playerBarViewModel = koinViewModel<PlayerBarViewModel>()

    val headerData by headerViewModel.uiState.collectAsState()
    val listUiState by listViewModel.uiState.collectAsState()
    val currentMediaItem by playerBarViewModel.uiState.collectAsState()

    val toaster = rememberToaster()
    var isShowListeningModeSwitchDialog by remember { mutableStateOf(false) }
    var unavailableAudio by remember { mutableStateOf<PlaylistDetailListEvent.ShowAudioUnavailable?>(null) }

    LaunchedEffect(Unit) {
        headerViewModel.eventFlow.collect { event ->
            when (event) {
                PlaylistDetailHeaderEvent.NavigateToAddAudioMediaScreen -> navigateToAddAudioMediaScreen(playlistId, headerData.name)
                PlaylistDetailHeaderEvent.NavigateToEditPlaylistScreen -> navigateToPlaylistEditScreen(playlistId, null)
                PlaylistDetailHeaderEvent.NavigateToListeningModeScreen -> navigateToListeningMode()
                PlaylistDetailHeaderEvent.ConfirmListeningMode -> isShowListeningModeSwitchDialog = true
                is PlaylistDetailHeaderEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    ListeningModeSwitchDialog(
        playlistName = if (isShowListeningModeSwitchDialog) headerData.name else null,
        onConfirm = { headerViewModel.sendIntent(PlaylistDetailHeaderIntent.OnConfirmListeningMode) },
        onDismiss = { isShowListeningModeSwitchDialog = false },
    )

    LaunchedEffect(Unit) {
        listViewModel.eventFlow.collect { event ->
            when (event) {
                is PlaylistDetailListEvent.NavigateToAudioDetailScreen -> navigateToAudioDetailScreen(event.audioMediaId)
                is PlaylistDetailListEvent.NavigateToAudioEditScreen -> navigateToAudioEditScreen(event.audioMediaId)
                is PlaylistDetailListEvent.NavigateToPlaylistEditScreen -> navigateToPlaylistEditScreen(
                    playlistId,
                    event.focusAudioMediaId,
                )
                is PlaylistDetailListEvent.ShowToast -> toaster.show(event.message)
                is PlaylistDetailListEvent.ShowAudioUnavailable -> unavailableAudio = event
            }
        }
    }

    AudioUnavailableDialog(
        mediaName = unavailableAudio?.mediaName,
        onClickDetail = {
            unavailableAudio?.let { navigateToAudioDetailScreen(it.audioMediaId) }
            unavailableAudio = null
        },
        onDismiss = { unavailableAudio = null },
    )

    PlaylistDetailScreen(
        playlistId = playlistId,
        navigateToBack = navigateToBack,
        headerData = headerData,
        audioPlayDataList = listUiState.audioList,
        isAudioListLoaded = listUiState.isLoaded,
        isBasePlaylist = headerData.isBasePlaylist,
        playerBar = currentMediaItem,
        navigateToPlayerDetail = navigateToPlayerDetail,
        focusAudioMediaId = focusAudioMediaId,
        sendPlaylistDetailListIntent = listViewModel::sendIntent,
        sendPlaylistDetailHeaderIntent = headerViewModel::sendIntent,
        sendPlayerBarIntent = playerBarViewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Int,
    navigateToBack: () -> Unit,
    headerData: PlaylistDetailHeaderUiState,
    audioPlayDataList: List<PlaylistDetailListItemUiState>,
    isAudioListLoaded: Boolean,
    isBasePlaylist: Boolean,
    playerBar: PlayerBarUiState,
    navigateToPlayerDetail: () -> Unit,
    focusAudioMediaId: Int? = null,
    sendPlaylistDetailListIntent: (PlaylistDetailListIntent) -> Unit,
    sendPlaylistDetailHeaderIntent: (PlaylistDetailHeaderIntent) -> Unit,
    sendPlayerBarIntent: (PlayerBarIntent) -> Unit,
) {
    // 곡이 많을수록 늦게 차는 자리라, 성능 측정이 "열어서 목록까지 보이기" 를 잴 수 있게 알린다.
    ReportFullyDrawnEffect(isDrawn = isAudioListLoaded)

    val isSideBySide = isLandscapeWindow()
    val scrollState = rememberLazyListState()
    val reorderState = rememberReorderState(
        listState = scrollState,
        dataList = audioPlayDataList,
        idOf = { it.id },
        // 세로에서는 목록이 상단 바 밑까지 그려진다. 가로에서는 목록 위를 덮는 것이 없다.
        topInset = if (isSideBySide) {
            0.dp
        } else {
            WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + JellyTubeTopAppBarDefaults.height
        },
    )
    var isSearchFieldVisible by rememberSaveable { mutableStateOf(false) }
    var searchInput by rememberSaveable { mutableStateOf("") }
    fun changeSearchInput(text: String) {
        searchInput = text
        sendPlaylistDetailListIntent(PlaylistDetailListIntent.OnChangeSearchText(text))
    }
    fun closeSearchField() {
        isSearchFieldVisible = false
        changeSearchInput("")
    }
    val itemFocus = rememberListItemFocusState(
        listState = scrollState,
        focusId = focusAudioMediaId,
        ids = remember(audioPlayDataList) { audioPlayDataList.map { it.id } },
        // 세로에서는 머리말이 목록의 첫 항목이다.
        indexOffset = if (isSideBySide) 0 else 1,
    )
    val maxOffset = with(LocalDensity.current) { 280.dp.toPx() }
    // 스크롤 위치를 여기서 바로 읽으면 프레임마다 목록까지 다시 구성된다. 읽는 자리를 상단 바
    // 안으로 가둬 재구성 범위를 거기로 좁힌다.
    val topBarProgress = remember(maxOffset) {
        derivedStateOf {
            val scrollOffset = if (scrollState.firstVisibleItemIndex == 0) {
                min(scrollState.firstVisibleItemScrollOffset.toFloat(), maxOffset)
            } else {
                maxOffset
            }
            EaseIn.transform(min(scrollOffset / maxOffset, 1f))
        }
    }
    val isSearching = searchInput.isNotEmpty()
    // 재생 위치까지 든 playerBar 를 행 람다에서 읽으면 폴링마다 보이는 행이 전부 다시 그려진다.
    val nowPlayingAudioMediaId = playerBar.nowPlayingMediaIdIn(playlistId)
    val isPlaybackPlaying = playerBar.isPlaying

    val header: @Composable (innerPadding: PaddingValues) -> Unit = { innerPadding ->
        PlaylistDetailHeaderView(
            innerPaddingValues = innerPadding,
            headerData = headerData,
            isBasePlaylist = isBasePlaylist,
            sendIntent = sendPlaylistDetailHeaderIntent,
            showControls = !isSideBySide,
        )
    }
    val searchToggle: @Composable () -> Unit = {
        SearchToggleButton(
            isSearchFieldVisible = isSearchFieldVisible,
            contentDescription = "음원 검색",
            onClick = {
                if (isSearchFieldVisible) closeSearchField() else isSearchFieldVisible = true
            },
        )
    }
    val playerBarView: @Composable () -> Unit = {
        PlayerBar(
            data = playerBar,
            sendIntent = sendPlayerBarIntent,
            onClickBar = navigateToPlayerDetail,
        )
    }
    val trackItems: LazyListScope.() -> Unit = {
        if (isAudioListLoaded && audioPlayDataList.isEmpty()) {
            item {
                PlaylistDetailListEmptyView(
                    modifier = Modifier,
                    searchText = searchInput,
                    isBasePlaylist = isBasePlaylist,
                    playlistType = headerData.type,
                    onClickAdd = {
                        sendPlaylistDetailHeaderIntent(PlaylistDetailHeaderIntent.OnClickAdd)
                    },
                )
            }
        }

        // 끄는 동안의 순서는 reorderState 가 들고 있다. 검색 중에는 목록이 필터
        // 결과라 끌어 옮기는 뜻이 정의되지 않으므로 원본을 그대로 그린다.
        val rowList = if (isSearching) audioPlayDataList else reorderState.items
        itemsIndexed(
            items = rowList,
            key = { _, item -> item.id }
        ) { _, item ->
            if (isSearching) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .animateItem()
                ) {
                    PlaylistDetailListItemView(
                        data = item,
                        modifier = Modifier.matchParentSize(),
                        canRemoveTrack = headerData.canRemoveTrack,
                        isSecretPlaylist = headerData.isSecretPlaylist,
                        isNowPlaying = item.id == nowPlayingAudioMediaId,
                        isPlaying = isPlaybackPlaying,
                        isDragging = false,
                        sendIntent = sendPlaylistDetailListIntent,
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
            } else {
                ReorderableItem(
                    state = reorderState,
                    id = item.id,
                    modifier = Modifier.height(80.dp),
                    longPressToStart = true,
                    onDragEnd = {
                        if (!reorderState.isOrderChanged) return@ReorderableItem
                        reorderState.getDraggingItemIndex()?.let {
                            sendPlaylistDetailListIntent(
                                PlaylistDetailListIntent.OnReorderAudioMedia(
                                    reorderData = item,
                                    targetData = audioPlayDataList[it],
                                ),
                            )
                        }
                    },
                ) { dragHandleModifier ->
                    PlaylistDetailListItemView(
                        data = item,
                        // 끌기를 행 전체가 받는다. 안쪽 탭 제스처는 자식이라 그대로 산다.
                        modifier = Modifier
                            .fillMaxSize()
                            .then(dragHandleModifier),
                        canRemoveTrack = headerData.canRemoveTrack,
                        isSecretPlaylist = headerData.isSecretPlaylist,
                        isNowPlaying = item.id == nowPlayingAudioMediaId,
                        isPlaying = isPlaybackPlaying,
                        isDragging = reorderState.draggingItemId == item.id,
                        sendIntent = sendPlaylistDetailListIntent,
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
    val searchField: @Composable (Modifier) -> Unit = { modifier ->
        CollapsibleSearchField(
            modifier = modifier,
            visible = isSearchFieldVisible,
            value = searchInput,
            placeholder = "음원 제목 검색",
            onValueChange = ::changeSearchInput,
            onClose = ::closeSearchField,
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (isSideBySide) return@Scaffold
            val progress = topBarProgress.value
            TopAppBar(
                expandedHeight = JellyTubeTopAppBarDefaults.height,
                title = {
                    Text(
                        headerData.name,
                        style = TopAppBarDetailTitleStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = progress)
                    )
                },
                navigationIcon = {
                    BackNavigationIconButton(onClick = { navigateToBack() })
                },
                actions = { searchToggle() },
                colors = JellyTubeTopAppBarDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = progress)
                )
            )
        },
        bottomBar = {
            if (isSideBySide) return@Scaffold
            Column {
                playerBarView()
                Box(
                    modifier = Modifier
                        .windowInsetsBottomHeight(WindowInsets.navigationBars)
                        .background(MaterialTheme.colorScheme.surface),
                )
            }
        }
    ) { innerPadding ->
        if (isSideBySide) {
            PlaylistDetailSideBySideView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                navigateToBack = navigateToBack,
                searchToggle = searchToggle,
                header = { header(PaddingValues()) },
                controls = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = screenHorizontalMargin, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlaylistDetailPlaybackTogglesView(
                            isShuffling = headerData.isShuffling,
                            isRepeating = headerData.isRepeating,
                            sendIntent = sendPlaylistDetailHeaderIntent,
                        )
                        PlaylistDetailActionButtonsView(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                            isBasePlaylist = isBasePlaylist,
                            sendIntent = sendPlaylistDetailHeaderIntent,
                            isCompact = true,
                        )
                    }
                },
                playerBar = playerBarView,
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = scrollState,
                    content = trackItems,
                )
                searchField(Modifier)
            }
            return@Scaffold
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                state = scrollState,
            ) {
                item { header(innerPadding) }
                trackItems()
            }

            searchField(Modifier.padding(top = innerPadding.calculateTopPadding()))
        }
    }
}

@Preview
@Composable
fun PlaylistDetailScreenPreview() {
    JellyTubeTheme {
        PlaylistDetailScreen(
            playlistId = 1,
            navigateToBack = {},
            headerData = PlaylistDetailHeaderUiState.getMock(),
            audioPlayDataList = PlaylistDetailListItemUiState.getMockList(),
            isAudioListLoaded = true,
            isBasePlaylist = false,
            playerBar = PlayerBarUiState.getMock(),
            navigateToPlayerDetail = {},
            sendPlaylistDetailListIntent = {},
            sendPlaylistDetailHeaderIntent = {},
            sendPlayerBarIntent = {},
        )
    }
}

@Preview
@Composable
fun PlaylistDetailScreenEmptyPreview() {
    JellyTubeTheme {
        PlaylistDetailScreen(
            playlistId = 1,
            navigateToBack = {},
            headerData = PlaylistDetailHeaderUiState.getMock(),
            audioPlayDataList = emptyList(),
            isAudioListLoaded = true,
            isBasePlaylist = false,
            playerBar = PlayerBarUiState.getMock(),
            navigateToPlayerDetail = {},
            sendPlaylistDetailListIntent = {},
            sendPlaylistDetailHeaderIntent = {},
            sendPlayerBarIntent = {},
        )
    }
}

