package com.kintmin.presentation.ui.audio_media_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.audio_media.rule.RedownloadSource
import com.kintmin.domain.edition.rule.EditionFeatures
import com.kintmin.presentation.component.artwork.FittedArtwork
import com.kintmin.presentation.component.artwork.FullScreenImageViewer
import com.kintmin.presentation.component.artwork.fittedArtworkHeight
import com.kintmin.presentation.component.core.BottomActionBar
import com.kintmin.presentation.component.core.BottomActionButton
import com.kintmin.presentation.component.core.JellyTubeDropdownMenu
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.designsystem.component.top_app_bar.JellyTubeTopAppBarDefaults
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.designsystem.theme.topOnly
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.device.AppPermission
import com.kintmin.presentation.platform.device.isDeviceAudioLibrarySupported
import com.kintmin.presentation.platform.device.rememberPermissionController
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.audio_media_detail.dialog.AudioEditRevertDialog
import com.kintmin.presentation.ui.audio_media_detail.dialog.KaraokeNumberInputDialog
import com.kintmin.presentation.ui.audio_media_detail.dialog.KaraokeUnlinkDialog
import com.kintmin.presentation.ui.audio_media_detail.dialog.MoveToDeviceDialog
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaActionProgressIndicator
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaActionRowView
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaActionUnlinkButton
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaDescriptionView
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaDetailInfoView
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaListeningView
import com.kintmin.presentation.ui.playlist_edit.dialog.DeleteFullAudioMediaListDialog
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AudioMediaDetailScreen(
    navigateToBack: () -> Unit,
    navigationToAudioMediaInformationEditScreen: (audioMediaId: Int) -> Unit,
    navigateToMainSearchTab: (url: String) -> Unit,
    navigateToPlaylistDetailScreen: (playlistId: Int, audioMediaId: Int) -> Unit,
    navigateToLyricsSearch: (audioMediaId: Int, query: String, durationSeconds: Double?, playbackDurationSeconds: Double?) -> Unit,
    navigateToLyricsViewer: (audioMediaId: Int) -> Unit,
    navigateToKaraokeSearch: (audioMediaId: Int, query: String) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
    navigateToDeviceSave: (audioMediaId: Int) -> Unit,
    navigateToKaraokePitch: (audioMediaId: Int) -> Unit,
) {
    val mainViewModel = koinViewModel<AudioMediaDetailViewModel>()

    val data by mainViewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val permissionController = rememberPermissionController()

    LaunchedEffect(Unit) {
        mainViewModel.eventFlow.collect { event ->
            when (event) {
                AudioMediaDetailEvent.OnNavigateToBack -> navigateToBack()
                is AudioMediaDetailEvent.ShowToast ->
                    toaster.show(event.message)
            }
        }
    }

    AudioMediaDetailScreen(
        navigateToBack = navigateToBack,
        navigationToAudioMediaInformationEditScreen = navigationToAudioMediaInformationEditScreen,
        navigateToMainSearchTab = navigateToMainSearchTab,
        navigateToPlaylistDetailScreen = navigateToPlaylistDetailScreen,
        navigateToLyricsSearch = navigateToLyricsSearch,
        navigateToLyricsViewer = navigateToLyricsViewer,
        navigateToKaraokeSearch = navigateToKaraokeSearch,
        navigateToAudioEdit = navigateToAudioEdit,
        navigateToMelodyEdit = navigateToMelodyEdit,
        navigateToDeviceSave = navigateToDeviceSave,
        navigateToKaraokePitch = navigateToKaraokePitch,
        data = data,
        sendIntent = { intent ->
            // 음악 폴더에 쓰는 데 권한이 드는지는 OS 버전마다 다르고, 구현이 판단한다.
            if (intent == AudioMediaDetailIntent.OnClickMoveToDevice && !permissionController.isGranted(AppPermission.MediaStorage)) {
                permissionController.request(listOf(AppPermission.MediaStorage)) { result ->
                    if (result[AppPermission.MediaStorage] == true) mainViewModel.sendIntent(intent)
                    else toaster.show("저장 권한이 없어 기기로 옮길 수 없습니다.")
                }
            } else {
                mainViewModel.sendIntent(intent)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioMediaDetailScreen(
    navigateToBack: () -> Unit,
    navigationToAudioMediaInformationEditScreen: (audioMediaId: Int) -> Unit,
    navigateToMainSearchTab: (url: String) -> Unit,
    navigateToPlaylistDetailScreen: (playlistId: Int, audioMediaId: Int) -> Unit,
    navigateToLyricsSearch: (audioMediaId: Int, query: String, durationSeconds: Double?, playbackDurationSeconds: Double?) -> Unit,
    navigateToLyricsViewer: (audioMediaId: Int) -> Unit,
    navigateToKaraokeSearch: (audioMediaId: Int, query: String) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
    navigateToDeviceSave: (audioMediaId: Int) -> Unit,
    navigateToKaraokePitch: (audioMediaId: Int) -> Unit,
    data: AudioMediaDetailUiState,
    sendIntent: (AudioMediaDetailIntent) -> Unit,
) {
    var isShowDialog by remember { mutableStateOf(false) }
    var isMenuExpanded by remember { mutableStateOf(false) }
    var isShowKaraokeUnlinkDialog by remember { mutableStateOf(false) }
    var isShowKaraokeNumberInputDialog by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    var isShowAudioEditRevertDialog by remember { mutableStateOf(false) }
    var isShowMoveToDeviceDialog by remember { mutableStateOf(false) }
    var isShowFullScreenImageViewer by remember { mutableStateOf(false) }

    FullScreenImageViewer(
        imageFileFullPath = if (isShowFullScreenImageViewer) data.imageFileFullPath else null,
        onDismiss = { isShowFullScreenImageViewer = false },
    )

    DeleteFullAudioMediaListDialog(
        isShow = isShowDialog,
        onDismiss = { isShowDialog = false },
        selectedMediaCount = 1,
        deleteAudioMediaList = { sendIntent(AudioMediaDetailIntent.OnClickDeleteAudioMedia) },
        audioMediaName = data.audioMediaName,
        deviceCount = if (data.deviceAudioState != null) 1 else 0,
        redownloadableCount = if (data.webViewUrl != null && RedownloadSource.isRedownloadable(data.webViewUrl)) 1 else 0,
        melodyProjectCount = if (data.melodyProjectId != null) 1 else 0,
        isSecret = data.isSecret,
    )

    KaraokeNumberInputDialog(
        isShow = isShowKaraokeNumberInputDialog,
        onDismiss = { isShowKaraokeNumberInputDialog = false },
        onSubmit = { sendIntent(AudioMediaDetailIntent.OnSubmitKaraokeNumber(it)) },
    )

    KaraokeUnlinkDialog(
        isShow = isShowKaraokeUnlinkDialog,
        onDismiss = { isShowKaraokeUnlinkDialog = false },
        onConfirmUnlink = { sendIntent(AudioMediaDetailIntent.OnClickUnlinkKaraokeNumber) },
    )

    AudioEditRevertDialog(
        isShow = isShowAudioEditRevertDialog,
        onDismiss = { isShowAudioEditRevertDialog = false },
        onConfirmRevert = { sendIntent(AudioMediaDetailIntent.OnClickRevertAudioEdit) },
    )

    MoveToDeviceDialog(
        isShow = isShowMoveToDeviceDialog,
        onDismiss = { isShowMoveToDeviceDialog = false },
        onConfirmMove = { sendIntent(AudioMediaDetailIntent.OnClickMoveToDevice) },
    )

    val isSideBySide = isLandscapeWindow()
    val bottomAction: @Composable (Modifier) -> Unit = { modifier ->
        BottomActionBar(modifier = modifier) {
            BottomActionButton(
                text = "정보 수정",
                enabled = !data.isDeleted && !data.isDeleting,
                onClick = { navigationToAudioMediaInformationEditScreen(data.audioMediaId) },
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            DetailTopAppBar(
                title = "미디어 세부정보",
                onClickBack = { navigateToBack() },
                actions = {
                    if (data.isDeleting) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = JellyTubeProgressIndicatorDefaults.color,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    } else if (!data.isDeleted) {
                        Box {
                            IconButton(onClick = { isMenuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    modifier = Modifier.size(JellyTubeTopAppBarDefaults.iconSize),
                                    contentDescription = "더보기",
                                )
                            }
                            JellyTubeDropdownMenu(
                                expanded = isMenuExpanded,
                                onDismissRequest = { isMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("음원 파일 삭제") },
                                    colors = MenuDefaults.itemColors(textColor = JellyTubeTheme.colors.destructiveContent),
                                    onClick = {
                                        isMenuExpanded = false
                                        isShowDialog = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!isSideBySide) bottomAction(Modifier)
        }
    ) { innerPadding ->
        val infoItems: LazyListScope.() -> Unit = {
            item(key = -1) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large.topOnly())
                        .background(MaterialTheme.colorScheme.background)
                        .padding(top = 20.dp)
                ) {
                    AudioMediaDetailInfoView(
                        data = data,
                        onClickSource = { url ->
                            if (EditionFeatures.YOUTUBE) navigateToMainSearchTab(url) else uriHandler.openUri(url)
                        },
                    )

                    if (!data.isDeleted) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 20.dp, horizontal = screenHorizontalMargin),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )

                        AudioMediaActionRowView(
                            icon = Icons.Rounded.Lyrics,
                            title = if (data.hasLyrics) "가사" else "가사 검색",
                            description = if (data.hasLyrics) "저장됨" else null,
                            onClick = {
                                if (data.hasLyrics) {
                                    navigateToLyricsViewer(data.audioMediaId)
                                } else {
                                    navigateToLyricsSearch(
                                        data.audioMediaId,
                                        data.audioMediaName,
                                        data.audioDurationSeconds,
                                        data.playbackDurationSeconds,
                                    )
                                }
                            },
                        )

                        if (data.tjKaraokeNumber == null) {
                            AudioMediaActionRowView(
                                icon = Icons.Rounded.Mic,
                                title = if (EditionFeatures.KARAOKE_NUMBER_SEARCH) "TJ 노래방 번호 찾기" else "TJ 노래방 번호 입력",
                                onClick = {
                                    if (EditionFeatures.KARAOKE_NUMBER_SEARCH) {
                                        navigateToKaraokeSearch(data.audioMediaId, data.audioMediaName)
                                    } else {
                                        isShowKaraokeNumberInputDialog = true
                                    }
                                },
                            )
                        } else {
                            AudioMediaActionRowView(
                                icon = Icons.Rounded.Mic,
                                title = "TJ 노래방 번호",
                                description = data.tjKaraokeNumber,
                                onClick = null,
                                trailing = {
                                    AudioMediaActionUnlinkButton(
                                        contentDescription = "노래방 번호 연동 해제",
                                        onClick = { isShowKaraokeUnlinkDialog = true },
                                    )
                                },
                            )
                        }

                        val audioEditTrailing: (@Composable () -> Unit)? = when {
                            data.isAudioEditSaving -> {
                                { AudioMediaActionProgressIndicator() }
                            }
                            data.hasEditedAudio -> {
                                {
                                    AudioMediaActionUnlinkButton(
                                        contentDescription = "원본으로 되돌리기",
                                        onClick = { isShowAudioEditRevertDialog = true },
                                    )
                                }
                            }
                            else -> null
                        }
                        AudioMediaActionRowView(
                            icon = Icons.Rounded.ContentCut,
                            title = when {
                                data.isAudioEditSaving -> "편집본 저장 중"
                                data.hasEditedAudio -> "편집본 사용 중"
                                else -> "음원 편집"
                            },
                            description = if (data.hasEditedAudio && !data.isAudioEditSaving) data.playTime else null,
                            // 저장이 끝나면 편집본이 다시 연결되므로 저장 중에는 편집도 되돌리기도 막는다
                            enabled = !data.isAudioEditSaving,
                            onClick = { navigateToAudioEdit(data.audioMediaId) },
                            trailing = audioEditTrailing,
                        )
                        if (data.melodyProjectId != null) {
                            AudioMediaActionRowView(
                                icon = Icons.Rounded.Piano,
                                title = "프로젝트 열기",
                                onClick = { navigateToMelodyEdit(data.melodyProjectId) },
                            )
                        }
                        AudioMediaActionRowView(
                            icon = Icons.Rounded.GraphicEq,
                            title = "노래방 음정",
                            onClick = { navigateToKaraokePitch(data.audioMediaId) },
                            isExperimental = true,
                        )

                        AudioMediaActionRowView(
                            icon = Icons.Rounded.Alarm,
                            title = "알람음 및 벨소리로 쓰기",
                            onClick = { navigateToDeviceSave(data.audioMediaId) },
                        )

                        if (isDeviceAudioLibrarySupported && data.canMoveToDevice) {
                            AudioMediaActionRowView(
                                icon = Icons.Rounded.PhoneAndroid,
                                title = "기기로 옮기기",
                                description = "앱 용량을 줄입니다",
                                onClick = { isShowMoveToDeviceDialog = true },
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 20.dp, horizontal = screenHorizontalMargin),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )

                        // 파일 정보가 아니라 감상 통계라 위 격자와 구역을 가른다.
                        SectionHeader(text = "감상 기록")
                        if (data.isLoaded) {
                            AudioMediaListeningView(
                                playCount = data.playCount,
                                listenedText = data.listenedText,
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 20.dp, horizontal = screenHorizontalMargin),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }

                    if (!data.isDeleted) {
                        SectionHeader(text = "플레이리스트")
                        if (data.isLoaded && data.playlists.isEmpty()) {
                            Text(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
                                text = "아직 추가된 플레이리스트가 없습니다.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = JellyTubeTheme.colors.contentMuted,
                            )
                        }
                    }
                }
            }

            items(
                count = data.playlists.count(),
                key = { index -> data.playlists[index].playlistId }
            ) { index ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(MaterialTheme.colorScheme.background)
                        .clickable {
                            navigateToPlaylistDetailScreen(data.playlists[index].playlistId, data.audioMediaId)
                        }
                        .padding(horizontal = screenHorizontalMargin, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = data.playlists[index].playlistName,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        modifier = Modifier.padding(start = 12.dp),
                        text = "${data.playlists[index].playlistAddedTime} 추가",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (data.audioMediaDescription.isNotBlank()) {
                item(key = -3) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(bottom = 24.dp),
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 20.dp, horizontal = screenHorizontalMargin),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        AudioMediaDescriptionView(description = data.audioMediaDescription)
                    }
                }
            }
        }
        val fullScreenIcon: @Composable () -> Unit = {
            if (data.imageFileFullPath != null) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 16.dp, bottom = 16.dp)
                        .size(32.dp)
                        .background(
                            color = JellyTubeTheme.colors.overlayScrim,
                            shape = CircleShape,
                        )
                        .padding(6.dp),
                    tint = JellyTubeTheme.colors.overlayContent,
                )
            }
        }
        val artworkTapModifier = Modifier
            .clickable(enabled = data.imageFileFullPath != null) {
                isShowFullScreenImageViewer = true
            }
            .semantics {
                if (data.imageFileFullPath != null) {
                    contentDescription = "썸네일 크게 보기"
                }
            }

        if (isSideBySide) {
            val layoutDirection = LocalLayoutDirection.current
            val sidePadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(sidePadding)
                    // 떠 있는 버튼이 옆 내비게이션 바 폭을 한 번 더 비켜 가운데에서 밀려나지 않게 한다.
                    .consumeWindowInsets(sidePadding),
            ) {
                FittedArtwork(
                    imageFileFullPath = data.imageFileFullPath,
                    aspectRatio = data.imageAspectRatio,
                    modifier = Modifier
                        .width(SideColumnWidth)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface)
                        .then(artworkTapModifier),
                    overlay = {
                        Box(modifier = Modifier.align(Alignment.BottomEnd)) { fullScreenIcon() }
                    },
                )
                // 버튼은 정보 단 위에 띄운다. 목록이 버튼 밑까지 그려지게 그 높이만큼 끝을 비운다.
                var bottomActionHeight by remember { mutableIntStateOf(0) }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            bottom = with(LocalDensity.current) { bottomActionHeight.toDp() },
                        ),
                        content = infoItems,
                    )
                    bottomAction(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .onSizeChanged { bottomActionHeight = it.height },
                    )
                }
            }
            return@Scaffold
        }

        val layoutDirection = LocalLayoutDirection.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            val artworkHeight = fittedArtworkHeight(maxWidth, data.imageAspectRatio)
            FittedArtwork(
                imageFileFullPath = data.imageFileFullPath,
                aspectRatio = data.imageAspectRatio,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artworkHeight)
                    .background(MaterialTheme.colorScheme.surface),
            )
            // 리스트가 사진 위를 덮어 터치를 가져가므로 사진 탭과 확대 아이콘을 첫 칸이 들고 있다.
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // 버튼이 떠 있도록 목록이 그 아래까지 그려지게 한다.
                contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding()),
            ) {
                item(key = -2) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(artworkHeight)
                            .then(artworkTapModifier),
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        fullScreenIcon()
                    }
                }
                infoItems()
            }
        }
    }
}


@Preview
@Composable
fun AudioMediaDetailScreenPreview() {
    JellyTubeTheme {
        AudioMediaDetailScreen(
            navigateToBack = {},
            navigationToAudioMediaInformationEditScreen = {},
            navigateToMainSearchTab = {},
            navigateToPlaylistDetailScreen = { _, _ -> },
            navigateToLyricsSearch = { _, _, _, _ -> },
            navigateToLyricsViewer = {},
            navigateToKaraokeSearch = { _, _ -> },
            navigateToAudioEdit = {},
            navigateToMelodyEdit = {},
            navigateToDeviceSave = {},
            navigateToKaraokePitch = {},
            data = AudioMediaDetailUiState.getMock(),
            sendIntent = {}
        )
    }
}

@Preview
@Composable
fun AudioMediaDetailScreenDeletingPreview() {
    JellyTubeTheme {
        AudioMediaDetailScreen(
            navigateToBack = {},
            navigationToAudioMediaInformationEditScreen = {},
            navigateToMainSearchTab = {},
            navigateToPlaylistDetailScreen = { _, _ -> },
            navigateToLyricsSearch = { _, _, _, _ -> },
            navigateToLyricsViewer = {},
            navigateToKaraokeSearch = { _, _ -> },
            navigateToAudioEdit = {},
            navigateToMelodyEdit = {},
            navigateToDeviceSave = {},
            navigateToKaraokePitch = {},
            data = AudioMediaDetailUiState.getMock().copy(isDeleting = true),
            sendIntent = {}
        )
    }
}

@Preview
@Composable
fun AudioMediaDetailScreenDeletedPreview() {
    JellyTubeTheme {
        AudioMediaDetailScreen(
            navigateToBack = {},
            navigationToAudioMediaInformationEditScreen = {},
            navigateToMainSearchTab = {},
            navigateToPlaylistDetailScreen = { _, _ -> },
            navigateToLyricsSearch = { _, _, _, _ -> },
            navigateToLyricsViewer = {},
            navigateToKaraokeSearch = { _, _ -> },
            navigateToAudioEdit = {},
            navigateToMelodyEdit = {},
            navigateToDeviceSave = {},
            navigateToKaraokePitch = {},
            data = AudioMediaDetailUiState.getDeletedMock(),
            sendIntent = {}
        )
    }
}
