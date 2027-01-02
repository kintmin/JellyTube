package com.kintmin.presentation.ui.main

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.domain.playlist.model.PlaylistViewMode
import com.kintmin.presentation.animation.FloatingFieldVisibility
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.component.dialog.AppUpdateDialog
import com.kintmin.presentation.component.core.text_field.floatingField
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.TopAppBarRootTitleStyle
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.WebViewHandle
import com.kintmin.presentation.platform.device.appUpdateInstaller
import com.kintmin.presentation.platform.device.rememberAppVersionName
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.platform.rememberWebViewHandle
import com.kintmin.presentation.ui.audio_add.AudioAddView
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeSwitchDialog
import com.kintmin.presentation.ui.main.bottom_sheet.PlaylistReorderBottomSheet
import com.kintmin.presentation.ui.main.floating_action.MainFloatingActionButton
import com.kintmin.presentation.ui.main.music_lab.MusicLabView
import com.kintmin.presentation.ui.main.notice.BackupNoticeBanner
import com.kintmin.presentation.ui.main.notice.EmptyLibraryNoticeBanner
import com.kintmin.presentation.ui.main.playlist.PlaylistEvent
import com.kintmin.presentation.ui.main.playlist.PlaylistIntent
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState
import com.kintmin.presentation.ui.main.playlist.PlaylistView
import com.kintmin.presentation.ui.main.playlist.PlaylistViewModel
import com.kintmin.presentation.ui.main.tab_bar.MainBottomTabBar
import com.kintmin.presentation.ui.main.tab_bar.MainTabRail
import com.kintmin.presentation.ui.main.youtube_search.YOUTUBE_HOME_URL
import com.kintmin.presentation.ui.main.youtube_search.YoutubeCurrentUrlBar
import com.kintmin.presentation.ui.main.youtube_search.YoutubeDownloadEvent
import com.kintmin.presentation.ui.main.youtube_search.YoutubeDownloadIntent
import com.kintmin.presentation.ui.main.youtube_search.YoutubeDownloadViewModel
import com.kintmin.presentation.ui.main.youtube_search.dialog.SecretChangeOnDownloadDialog
import com.kintmin.presentation.ui.main.youtube_search.YoutubeUrlField
import com.kintmin.presentation.ui.main.youtube_search.YoutubeWebView
import com.kintmin.presentation.ui.music_making.MusicMakingView
import com.kintmin.presentation.ui.player_bar.PlayerBar
import com.kintmin.presentation.ui.player_bar.PlayerBarIntent
import com.kintmin.presentation.ui.player_bar.PlayerBarUiState
import com.kintmin.presentation.ui.player_bar.PlayerBarViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MainScreen(
    hintSecretPlaylistEntry: Boolean,
    navigateToPlaylistDetail: (id: Int, isBasePlaylist: Boolean) -> Unit,
    navigateToPlaylistEdit: (id: Int) -> Unit,
    navigateToPlaylistAdd: (id: Int, playlistName: String) -> Unit,
    navigateToSetting: () -> Unit,
    navigateToSecretPlaylist: () -> Unit,
    navigateToPlayerDetail: () -> Unit,
    navigateToPlaylistDownload: (url: String) -> Unit,
    navigateToFileShareReceive: () -> Unit,
    navigateToDataMigrationShare: () -> Unit,
    navigateToChordStudio: (startsFromTheme: Boolean) -> Unit,
    navigateToSeaCreature: (SeaCreatureGrowth) -> Unit,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToAbsolutePitch: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToTraining: () -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToExamAndPractice: () -> Unit,
    navigateToPlaylistTrack: (playlistId: Int, audioMediaId: Int, isBasePlaylist: Boolean) -> Unit,
    navigateToLyricsEdit: (audioMediaId: Int) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
    navigateToThumbnailEdit: (audioMediaId: Int) -> Unit,
    navigateToBackupRestore: () -> Unit,
    navigateToListeningMode: () -> Unit,
    navigateToMyMusic: () -> Unit,
) {
    val toaster = rememberToaster()
    val mainViewModel = koinViewModel<MainViewModel>()
    val downloadViewModel = if (EditionFeatures.YOUTUBE) koinViewModel<YoutubeDownloadViewModel>() else null
    val playlistViewModel = koinViewModel<PlaylistViewModel>()
    val playerBarViewModel = koinViewModel<PlayerBarViewModel>()

    val playlistUiState by playlistViewModel.uiState.collectAsState()
    val mainUiState by mainViewModel.uiState.collectAsState()
    val youtubeDownloadUiState = downloadViewModel?.uiState?.collectAsState()?.value
    val currentMediaItem by playerBarViewModel.uiState.collectAsState()

    // 탭을 옮겨도 인스턴스를 유지하려고 탭 바깥에서 만든다. 홈으로 돌리는 이벤트도 여기서 받는다.
    val webViewHandle = rememberWebViewHandle()

    val appVersion = rememberAppVersionName()
    val uriHandler = LocalUriHandler.current
    // 스토어에서 받은 앱의 새 버전은 그 스토어가 알린다.
    if (EditionFeatures.APP_UPDATE_FROM_GITHUB) {
        LaunchedEffect(Unit) {
            mainViewModel.sendIntent(MainIntent.CheckAppUpdate(appVersion))
        }
    }

    if (downloadViewModel != null) {
        LaunchedEffect(Unit) {
            downloadViewModel.eventFlow.collect { event ->
                when (event) {
                    is YoutubeDownloadEvent.ShowToast -> toaster.show(event.message)
                    YoutubeDownloadEvent.LoadYoutubeHome ->
                        webViewHandle.loadUrl(YOUTUBE_HOME_URL, clearHistoryAfterLoad = true)
                }
            }
        }
    }

    var listeningModeSwitchTarget by remember { mutableStateOf<PlaylistItemUiState?>(null) }
    LaunchedEffect(Unit) {
        playlistViewModel.eventFlow.collect { event ->
            when (event) {
                is PlaylistEvent.NavigateToPlaylistDetailScreen -> navigateToPlaylistDetail(event.playlistInfo.id, event.playlistInfo.isBasePlaylist)
                is PlaylistEvent.NavigateToPlaylistEditScreen -> navigateToPlaylistEdit(event.playlistId)
                is PlaylistEvent.NavigateToPlaylistAddScreen -> navigateToPlaylistAdd(event.playlistId, event.playlistName)
                is PlaylistEvent.ShowToast -> toaster.show(event.message)
                is PlaylistEvent.ConfirmListeningMode -> listeningModeSwitchTarget = event.data
                PlaylistEvent.NavigateToListeningModeScreen -> navigateToListeningMode()
            }
        }
    }

    ListeningModeSwitchDialog(
        playlistName = listeningModeSwitchTarget?.name,
        onConfirm = {
            listeningModeSwitchTarget?.let { playlistViewModel.sendIntent(PlaylistIntent.OnConfirmListeningMode(it)) }
        },
        onDismiss = { listeningModeSwitchTarget = null },
    )

    if (downloadViewModel != null && youtubeDownloadUiState != null) {
        SecretChangeOnDownloadDialog(
            pending = youtubeDownloadUiState.pendingSecretChange,
            onConfirm = { downloadViewModel.sendIntent(YoutubeDownloadIntent.OnConfirmSecretChange) },
            onDismiss = { downloadViewModel.sendIntent(YoutubeDownloadIntent.OnDismissSecretChange) },
        )
    }

    MainScreen(
        hintSecretPlaylistEntry = hintSecretPlaylistEntry,
        selectedTab = mainUiState.tabItem,
        playlist = playlistUiState.playlists,
        playlistViewMode = playlistUiState.viewMode,
        secretPlaylistNames = playlistUiState.secretPlaylistNames,
        playerBar = currentMediaItem,
        currentUrl = youtubeDownloadUiState?.currentUrl.orEmpty(),
        webViewHandle = webViewHandle,
        isBackupNoticeVisible = mainUiState.isBackupNoticeVisible,
        isBackupFolderUnavailable = mainUiState.isBackupFolderUnavailable,
        isLibraryEmpty = mainUiState.isLibraryEmpty,
        navigateToBackupRestore = navigateToBackupRestore,
        navigateToSetting = navigateToSetting,
        navigateToSecretPlaylist = navigateToSecretPlaylist,
        navigateToPlayerDetail = navigateToPlayerDetail,
        navigateToPlaylistDownload = navigateToPlaylistDownload,
        navigateToFileShareReceive = navigateToFileShareReceive,
        navigateToDataMigrationShare = navigateToDataMigrationShare,
        navigateToChordStudio = navigateToChordStudio,
        navigateToSeaCreature = navigateToSeaCreature,
        navigateToArcade = navigateToArcade,
        navigateToArcadeRun = navigateToArcadeRun,
        navigateToAbsolutePitch = navigateToAbsolutePitch,
        navigateToDailyTask = navigateToDailyTask,
        navigateToTraining = navigateToTraining,
        navigateToWrongAnswerNote = navigateToWrongAnswerNote,
        navigateToExamAndPractice = navigateToExamAndPractice,
        navigateToPlaylistTrack = navigateToPlaylistTrack,
        navigateToLyricsEdit = navigateToLyricsEdit,
        navigateToAudioEdit = navigateToAudioEdit,
        navigateToMelodyEdit = navigateToMelodyEdit,
        navigateToThumbnailEdit = navigateToThumbnailEdit,
        navigateToMyMusic = navigateToMyMusic,
        sendMainIntent = mainViewModel::sendIntent,
        sendYoutubeDownloadIntent = { intent -> downloadViewModel?.sendIntent(intent) },
        sendPlaylistIntent = playlistViewModel::sendIntent,
        sendPlayerBarIntent = playerBarViewModel::sendIntent,
    )

    if (playlistUiState.isReorderBottomSheetVisible) {
        PlaylistReorderBottomSheet(
            playlists = playlistUiState.playlists.filterNot { it.isBasePlaylist },
            onReorder = { orderedIds ->
                playlistViewModel.sendIntent(PlaylistIntent.OnReorderPlaylist(orderedIds))
            },
            onDismissRequest = {
                playlistViewModel.sendIntent(PlaylistIntent.OnDismissReorderBottomSheet)
            },
        )
    }

    // 첫 받기에 뜬 알림 질문과 겹치지 않게 한다. 새 버전은 그 질문을 닫은 뒤에 이어서 뜬다.
    val isNotificationNoticeVisible by koinInject<NotificationNotice>().isVisible.collectAsState()
    AppUpdateDialog(
        versionName = mainUiState.availableUpdate?.versionName?.takeUnless { isNotificationNoticeVisible },
        onDownload = { mainUiState.availableUpdate?.let { uriHandler.openUri(appUpdateInstaller.installUri(it.downloadUrl)) } },
        onDismiss = { mainViewModel.sendIntent(MainIntent.DismissAppUpdate) },
        onIgnore = { mainViewModel.sendIntent(MainIntent.IgnoreAppUpdate) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    selectedTab: MainTabItem,
    hintSecretPlaylistEntry: Boolean = false,
    playlist: List<PlaylistItemUiState>,
    playlistViewMode: PlaylistViewMode = PlaylistViewMode.DEFAULT,
    secretPlaylistNames: List<String>? = null,
    playerBar: PlayerBarUiState,
    currentUrl: String,
    webViewHandle: WebViewHandle = rememberWebViewHandle(),
    isBackupNoticeVisible: Boolean,
    isBackupFolderUnavailable: Boolean = false,
    isLibraryEmpty: Boolean = false,
    navigateToBackupRestore: () -> Unit,
    navigateToSetting: () -> Unit,
    navigateToSecretPlaylist: () -> Unit,
    navigateToPlayerDetail: () -> Unit,
    navigateToPlaylistDownload: (url: String) -> Unit,
    navigateToFileShareReceive: () -> Unit,
    navigateToDataMigrationShare: () -> Unit,
    navigateToChordStudio: (startsFromTheme: Boolean) -> Unit,
    navigateToSeaCreature: (SeaCreatureGrowth) -> Unit,
    navigateToArcade: () -> Unit,
    navigateToArcadeRun: () -> Unit,
    navigateToAbsolutePitch: () -> Unit,
    navigateToDailyTask: (TrainingTask) -> Unit,
    navigateToTraining: () -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToExamAndPractice: () -> Unit,
    navigateToPlaylistTrack: (playlistId: Int, audioMediaId: Int, isBasePlaylist: Boolean) -> Unit,
    navigateToLyricsEdit: (audioMediaId: Int) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
    navigateToThumbnailEdit: (audioMediaId: Int) -> Unit,
    navigateToMyMusic: () -> Unit = {},
    sendMainIntent: (MainIntent) -> Unit,
    sendYoutubeDownloadIntent: (YoutubeDownloadIntent) -> Unit,
    sendPlaylistIntent: (PlaylistIntent) -> Unit,
    sendPlayerBarIntent: (PlayerBarIntent) -> Unit,
) {
    var isSearchFieldVisible by rememberSaveable { mutableStateOf(false) }
    var searchInput by rememberSaveable { mutableStateOf("") }
    val tabSaveableStateHolder = rememberSaveableStateHolder()
    val keyboardController = LocalSoftwareKeyboardController.current

    fun submitSearchUrl() {
        val normalizedUrl = normalizeUrl(searchInput)
        if (normalizedUrl.isBlank()) return
        searchInput = normalizedUrl
        sendYoutubeDownloadIntent(YoutubeDownloadIntent.OnChangeUrl(normalizedUrl))
        keyboardController?.hide()
    }

    // 검색 탭은 방향과 상관없이 상단바를 두지 않는다. 유튜브 페이지가 제 머리말을 가져 막대가 둘 겹쳐
    // 보인다. 그 탭의 동작은 받기 버튼 위에 띄운다. 가로의 플레이리스트 탭은 제목줄을 왼쪽 기둥으로 옮긴다.
    val isLandscape = isLandscapeWindow()
    fun toggleSearchField() {
        val showSearchBar = !isSearchFieldVisible
        isSearchFieldVisible = showSearchBar
        if (showSearchBar) {
            searchInput = ""
        }
    }
    val searchFieldToggleDescription = if (isSearchFieldVisible) "URL 입력창 닫기" else "URL 입력창 열기"

    val title: @Composable () -> Unit = {
        LongPressHintBox(
            isHintRequested = hintSecretPlaylistEntry && selectedTab == MainTabItem.Playlist,
        ) {
            Text(
                // 유튜브 탭은 제목줄을 두지 않는다.
                text = when (selectedTab) {
                    MainTabItem.AddAudio -> "가져오기"
                    MainTabItem.MusicMaking -> "음악 만들기"
                    MainTabItem.MusicLab -> "뮤직랩"
                    else -> "플레이리스트"
                },
                style = TopAppBarRootTitleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (selectedTab == MainTabItem.Playlist) {
                    // 숨은 입구다. 눌림 표시도 접근성 동작도 두지 않아 있는지 드러나지 않게 한다.
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onLongPress = { navigateToSecretPlaylist() })
                    }
                } else {
                    Modifier
                }
            )
        }
    }
    val actions: @Composable RowScope.() -> Unit = {
        if (selectedTab == MainTabItem.Playlist) {
            IconButton(onClick = navigateToMyMusic) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                    contentDescription = "나의 음악 화면으로 이동",
                )
            }
        }
        // 순서 변경은 내 플레이리스트에만 걸리므로 그 섹션 머리말이 갖는다.
        // 상단바에는 화면 전체에 걸리는 것만 남긴다.
        IconButton(
            onClick = navigateToSetting,
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                contentDescription = "설정 화면으로 이동",
            )
        }
    }
    val playerBarView: @Composable () -> Unit = {
        PlayerBar(
            data = playerBar,
            sendIntent = sendPlayerBarIntent,
            onClickBar = navigateToPlayerDetail,
        )
    }
    val onSelectTab: (MainTabItem) -> Unit = { sendMainIntent(MainIntent.ChangeTab(it)) }
    // 탭 막대를 직접 누른 때만 온다. 딥링크·뒤로가기로 탭이 바뀌는 길은 여기를 지나지 않는다.
    val onReselectTab: (MainTabItem) -> Unit = { tab ->
        if (tab == MainTabItem.Search) sendYoutubeDownloadIntent(YoutubeDownloadIntent.OnClickYoutubeHome)
    }
    val reselectLabel = if (selectedTab == MainTabItem.Search) "유튜브 홈으로 이동" else null
    // 유튜브 탭은 웹 히스토리를 먼저 소비하므로 그 탭의 웹뷰가 직접 받는다.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = selectedTab != MainTabItem.Playlist && selectedTab != MainTabItem.Search,
    ) {
        onSelectTab(MainTabItem.Playlist)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            if (!isLandscape && selectedTab != MainTabItem.Search) {
                TopAppBar(
                    expandedHeight = JellyTubeTopAppBarDefaults.height,
                    title = title,
                    actions = actions,
                    colors = JellyTubeTopAppBarDefaults.colors(),
                )
            }
        },
        bottomBar = {
            if (!isLandscape) {
                Column {
                    playerBarView()
                    MainBottomTabBar(
                        selectedTab = selectedTab,
                        onSelectTab = onSelectTab,
                        onReselectTab = onReselectTab,
                        reselectLabel = reselectLabel,
                    )
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (isLandscape) {
                MainTabRail(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab,
                    onReselectTab = onReselectTab,
                    reselectLabel = reselectLabel,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.weight(1f)) {
                    tabSaveableStateHolder.SaveableStateProvider(key = selectedTab.name) {
                        when (selectedTab) {
                            MainTabItem.Search -> if (EditionFeatures.YOUTUBE) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    YoutubeWebView(
                                        currentUrl = currentUrl,
                                        webViewHandle = webViewHandle,
                                        sendIntent = sendYoutubeDownloadIntent,
                                        onNavigateToPlaylist = { onSelectTab(MainTabItem.Playlist) },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    FloatingFieldVisibility(visible = isSearchFieldVisible) {
                                        Column {
                                            YoutubeUrlField(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = screenHorizontalMargin, vertical = 8.dp)
                                                    .floatingField(),
                                                value = searchInput,
                                                onValueChange = { searchInput = it },
                                                onSubmit = { submitSearchUrl() },
                                            )
                                            YoutubeCurrentUrlBar(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = screenHorizontalMargin, end = screenHorizontalMargin, bottom = 8.dp)
                                                    .floatingField(),
                                                url = currentUrl,
                                            )
                                        }
                                    }
                                    // Scaffold 의 FAB 자리는 아래 막대 위라서, 재생바가 내용 안으로 들어오는 가로에서는 재생바를 덮는다.
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(16.dp),
                                        horizontalAlignment = Alignment.End,
                                    ) {
                                        SmallFloatingActionButton(onClick = ::toggleSearchField) {
                                            Icon(
                                                imageVector = if (isSearchFieldVisible) Icons.Rounded.Close else Icons.Rounded.Link,
                                                contentDescription = searchFieldToggleDescription,
                                            )
                                        }
                                        MainFloatingActionButton(
                                            currentUrl = currentUrl,
                                            onClickDownload = { url, playlistId ->
                                                sendYoutubeDownloadIntent(YoutubeDownloadIntent.OnClickDownload(url, playlistId))
                                            },
                                            navigateToPlaylistDownload = navigateToPlaylistDownload,
                                        )
                                    }
                                }
                            }

                            // 백업 안내는 보관함을 보는 자리에 둔다 — 지킬 것이 거기 있다.
                            MainTabItem.Playlist -> PlaylistView(
                                modifier = Modifier.fillMaxSize(),
                                data = playlist,
                                viewMode = playlistViewMode,
                                nowPlayingPlaylistId = playerBar.playlistId,
                                isPlaybackPlaying = playerBar.isPlaying,
                                nowPlayingImageFileFullPath = playerBar.imageFileFullPath,
                                sendIntent = sendPlaylistIntent,
                                secretPlaylistNames = secretPlaylistNames,
                                // 위 여백은 목록의 contentPadding 이 이미 준다.
                                header = when {
                                    isLibraryEmpty -> {
                                        {
                                            EmptyLibraryNoticeBanner(
                                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                                                onClickImport = { onSelectTab(MainTabItem.AddAudio) },
                                                onClickRestore = navigateToBackupRestore,
                                            )
                                        }
                                    }

                                    isBackupNoticeVisible -> {
                                        {
                                            BackupNoticeBanner(
                                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                                                isFolderUnavailable = isBackupFolderUnavailable,
                                                onClickChooseFolder = navigateToBackupRestore,
                                                onDismiss = { sendMainIntent(MainIntent.DismissBackupNotice) },
                                            )
                                        }
                                    }

                                    else -> null
                                },
                                isSideBySide = isLandscape,
                                sideTitleBar = {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(JellyTubeTopAppBarDefaults.height)
                                            .padding(start = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) { title() }
                                        actions()
                                    }
                                },
                                sidePlayerBar = playerBarView,
                            )

                            MainTabItem.AddAudio -> AudioAddView(
                                modifier = Modifier.fillMaxSize(),
                                navigateToFileShareReceive = navigateToFileShareReceive,
                                navigateToDataMigrationShare = navigateToDataMigrationShare,
                                navigateToPlaylistTrack = navigateToPlaylistTrack,
                                navigateToLyricsEdit = navigateToLyricsEdit,
                                navigateToAudioEdit = navigateToAudioEdit,
                                navigateToThumbnailEdit = navigateToThumbnailEdit,
                            )

                            MainTabItem.MusicMaking -> MusicMakingView(
                                modifier = Modifier.fillMaxSize(),
                                navigateToChordStudio = navigateToChordStudio,
                                navigateToMelodyEdit = navigateToMelodyEdit,
                            )

                            MainTabItem.MusicLab -> MusicLabView(
                                modifier = Modifier.fillMaxSize(),
                                navigateToSeaCreature = navigateToSeaCreature,
                                navigateToArcade = navigateToArcade,
                                navigateToArcadeRun = navigateToArcadeRun,
                                navigateToAbsolutePitch = navigateToAbsolutePitch,
                                navigateToDailyTask = navigateToDailyTask,
                                navigateToTraining = navigateToTraining,
                                navigateToWrongAnswerNote = navigateToWrongAnswerNote,
                                navigateToExamAndPractice = navigateToExamAndPractice,
                            )

                        }
                    }
                }
                // 플레이리스트 탭은 재생바를 오른쪽 그리드 아래에만 둔다. 그 탭이 직접 그린다.
                if (isLandscape && selectedTab != MainTabItem.Playlist) {
                    playerBarView()
                }
            }
        }
    }
}

@Preview
@Composable
fun MainScreenSearchTabPreview() {
    JellyTubeTheme {
        MainScreen(
            selectedTab = MainTabItem.Search,
            playlist = PlaylistItemUiState.getMockList(),
            playerBar = PlayerBarUiState.getMock(),
            currentUrl = "",
            isBackupNoticeVisible = false,
            navigateToBackupRestore = {},
            navigateToSetting = {},
            navigateToSecretPlaylist = {},
            navigateToPlayerDetail = {},
            navigateToPlaylistDownload = {},
            navigateToFileShareReceive = {},
            navigateToDataMigrationShare = {},
            navigateToChordStudio = {},
            navigateToSeaCreature = {},
            navigateToArcade = {},
            navigateToArcadeRun = {},
            navigateToAbsolutePitch = {},
            navigateToDailyTask = {},
            navigateToTraining = {},
            navigateToWrongAnswerNote = {},
            navigateToExamAndPractice = {},
            navigateToPlaylistTrack = { _, _, _ -> },
            navigateToLyricsEdit = {},
            navigateToAudioEdit = {},
            navigateToMelodyEdit = {},
            navigateToThumbnailEdit = {},
            sendMainIntent = {},
            sendYoutubeDownloadIntent = {},
            sendPlaylistIntent = {},
            sendPlayerBarIntent = {},
        )
    }
}

@Preview
@Composable
fun MainScreenPlayTabPreview() {
    JellyTubeTheme {
        MainScreen(
            selectedTab = MainTabItem.Playlist,
            playlist = PlaylistItemUiState.getMockList(),
            playerBar = PlayerBarUiState.getMock(),
            currentUrl = "",
            isBackupNoticeVisible = false,
            navigateToBackupRestore = {},
            navigateToSetting = {},
            navigateToSecretPlaylist = {},
            navigateToPlayerDetail = {},
            navigateToPlaylistDownload = {},
            navigateToFileShareReceive = {},
            navigateToDataMigrationShare = {},
            navigateToChordStudio = {},
            navigateToSeaCreature = {},
            navigateToArcade = {},
            navigateToArcadeRun = {},
            navigateToAbsolutePitch = {},
            navigateToDailyTask = {},
            navigateToTraining = {},
            navigateToWrongAnswerNote = {},
            navigateToExamAndPractice = {},
            navigateToPlaylistTrack = { _, _, _ -> },
            navigateToLyricsEdit = {},
            navigateToAudioEdit = {},
            navigateToMelodyEdit = {},
            navigateToThumbnailEdit = {},
            sendMainIntent = {},
            sendYoutubeDownloadIntent = {},
            sendPlaylistIntent = {},
            sendPlayerBarIntent = {},
        )
    }
}

@Preview
@Composable
fun MainScreenPlayTabBackupNoticePreview() {
    JellyTubeTheme {
        MainScreen(
            selectedTab = MainTabItem.Playlist,
            playlist = PlaylistItemUiState.getMockList(),
            playerBar = PlayerBarUiState.getMock(),
            currentUrl = "",
            isBackupNoticeVisible = true,
            navigateToBackupRestore = {},
            navigateToSetting = {},
            navigateToSecretPlaylist = {},
            navigateToPlayerDetail = {},
            navigateToPlaylistDownload = {},
            navigateToFileShareReceive = {},
            navigateToDataMigrationShare = {},
            navigateToChordStudio = {},
            navigateToSeaCreature = {},
            navigateToArcade = {},
            navigateToArcadeRun = {},
            navigateToAbsolutePitch = {},
            navigateToDailyTask = {},
            navigateToTraining = {},
            navigateToWrongAnswerNote = {},
            navigateToExamAndPractice = {},
            navigateToPlaylistTrack = { _, _, _ -> },
            navigateToLyricsEdit = {},
            navigateToAudioEdit = {},
            navigateToMelodyEdit = {},
            navigateToThumbnailEdit = {},
            sendMainIntent = {},
            sendYoutubeDownloadIntent = {},
            sendPlaylistIntent = {},
            sendPlayerBarIntent = {},
        )
    }
}

private fun normalizeUrl(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) return ""

    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

