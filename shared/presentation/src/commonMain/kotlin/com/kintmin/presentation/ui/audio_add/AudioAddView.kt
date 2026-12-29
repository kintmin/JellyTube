package com.kintmin.presentation.ui.audio_add

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MobileScreenShare
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.designsystem.component.ProgressBar
import com.kintmin.presentation.component.artwork.AudioArtwork
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistSelectorBottomSheet
import com.kintmin.presentation.component.core.card.CardRow
import com.kintmin.presentation.component.core.card.CardRowDivider
import com.kintmin.presentation.component.core.card.CardRowGroup
import com.kintmin.presentation.component.core.card.NavigateCard
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.designsystem.theme.JellyTubeButtonColors
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.platform.device.AppPermission
import com.kintmin.presentation.platform.device.SystemSettingsTarget
import com.kintmin.presentation.platform.device.isDeviceAudioLibrarySupported
import com.kintmin.presentation.platform.device.rememberPermissionController
import com.kintmin.presentation.platform.device.rememberSystemSettingsOpener
import com.kintmin.presentation.platform.picker.rememberAudioFilePicker
import com.kintmin.presentation.platform.picker.rememberAudioFolderPicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.audio_add.dialog.DeviceAudioPermissionDialog
import com.kintmin.presentation.ui.audio_add.import_sheet.AudioImportBottomSheetView
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AudioAddView(
    navigateToFileShareReceive: () -> Unit,
    navigateToDataMigrationShare: () -> Unit,
    navigateToPlaylistTrack: (playlistId: Int, audioMediaId: Int, isBasePlaylist: Boolean) -> Unit,
    navigateToLyricsEdit: (audioMediaId: Int) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToThumbnailEdit: (audioMediaId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<AudioAddViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val permissionController = rememberPermissionController()
    val systemSettingsOpener = rememberSystemSettingsOpener()
    var isDeviceAudioPermissionDialogVisible by remember { mutableStateOf(false) }
    val audioFilePicker = rememberAudioFilePicker(startAtAudioRoot = true) { fileIdentifiers ->
        viewModel.sendIntent(AudioAddIntent.OnAudioFilesSelected(fileIdentifiers))
    }
    val audioFolderPicker = rememberAudioFolderPicker { folderId ->
        viewModel.sendIntent(AudioAddIntent.OnAudioFolderSelected(folderId))
    }

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                // 권한 없이 열면 고른 파일이 조용히 복사돼 앱과 기기에 두 벌이 남는다.
                AudioAddEvent.LaunchAudioFilePicker ->
                    if (isDeviceAudioLibrarySupported && !permissionController.isGranted(AppPermission.DeviceAudio)) {
                        permissionController.request(listOf(AppPermission.DeviceAudio)) { result ->
                            if (result[AppPermission.DeviceAudio] == true) {
                                audioFilePicker.launch()
                            } else {
                                isDeviceAudioPermissionDialogVisible = true
                            }
                        }
                    } else {
                        audioFilePicker.launch()
                    }

                AudioAddEvent.LaunchAudioFolderPicker -> audioFolderPicker.launch()

                AudioAddEvent.RequestDeviceAudioPermission ->
                    if (permissionController.isGranted(AppPermission.DeviceAudio)) {
                        viewModel.sendIntent(AudioAddIntent.OnDeviceAudioPermissionGranted)
                    } else {
                        permissionController.request(listOf(AppPermission.DeviceAudio)) { result ->
                            if (result[AppPermission.DeviceAudio] == true) {
                                viewModel.sendIntent(AudioAddIntent.OnDeviceAudioPermissionGranted)
                            } else {
                                isDeviceAudioPermissionDialogVisible = true
                            }
                        }
                    }

                AudioAddEvent.NavigateToFileShareReceive -> navigateToFileShareReceive()
                AudioAddEvent.NavigateToDataMigrationShare -> navigateToDataMigrationShare()
                is AudioAddEvent.NavigateToPlaylistTrack ->
                    navigateToPlaylistTrack(event.playlistId, event.audioMediaId, event.isBasePlaylist)
                is AudioAddEvent.NavigateToLyricsEdit -> navigateToLyricsEdit(event.audioMediaId)
                is AudioAddEvent.NavigateToAudioEdit -> navigateToAudioEdit(event.audioMediaId)
                is AudioAddEvent.NavigateToThumbnailEdit -> navigateToThumbnailEdit(event.audioMediaId)
                is AudioAddEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    DeviceAudioPermissionDialog(
        isShow = isDeviceAudioPermissionDialogVisible,
        onOpenSettings = {
            isDeviceAudioPermissionDialogVisible = false
            if (!systemSettingsOpener.open(SystemSettingsTarget.AppPermissions)) {
                toaster.show("설정을 열 수 없습니다. 직접 설정 앱에서 허용해주세요.")
            }
        },
        onDismiss = { isDeviceAudioPermissionDialogVisible = false },
    )

    AudioAddView(
        uiState = uiState,
        sendIntent = viewModel::sendIntent,
        modifier = modifier,
    )
}

@Composable
fun AudioAddView(
    uiState: AudioAddUiState,
    sendIntent: (AudioAddIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isImportPlaylistBottomSheetVisible) {
        DownloadPlaylistSelectorBottomSheet(
            playlistList = uiState.selectablePlaylistList,
            isSecretModeEnabled = uiState.isSecretModeEnabled,
            onSelectPlaylist = { sendIntent(AudioAddIntent.OnSelectImportPlaylist(it)) },
            onDismissRequest = { sendIntent(AudioAddIntent.OnDismissImportPlaylistBottomSheet) },
            onCreatePlaylist = { title, type -> sendIntent(AudioAddIntent.OnCreateImportPlaylist(title, type)) },
        )
    }
    if (uiState.isImportBottomSheetVisible) {
        AudioImportBottomSheetView(
            isDeviceFolderListSupported = isDeviceAudioLibrarySupported,
            folderList = uiState.deviceFolderList,
            onClickPickFiles = { sendIntent(AudioAddIntent.OnClickImportAudio) },
            onSelectFolder = { sendIntent(AudioAddIntent.OnSelectDeviceFolder(it)) },
            onClickPickFolder = { sendIntent(AudioAddIntent.OnClickImportFolder) },
            onDismissRequest = { sendIntent(AudioAddIntent.OnDismissImportBottomSheet) },
        )
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        val pcRow = @Composable {
            CardRowDivider()
            CardRow(
                icon = Icons.Rounded.Computer,
                title = "PC에서 받기",
                onClick = { sendIntent(AudioAddIntent.OnClickFileShareReceive) },
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isDeviceAudioLibrarySupported) {
                NavigateCard(
                    icon = Icons.Rounded.FolderOpen,
                    title = "파일에서 가져오기",
                    description = "폴더째 등록하거나 파일을 직접 고릅니다",
                    onClick = { sendIntent(AudioAddIntent.OnClickImportDeviceAudio) },
                    opensScreen = false,
                    footer = pcRow,
                )
            } else {
                NavigateCard(
                    icon = Icons.Rounded.FolderOpen,
                    title = "파일에서 가져오기",
                    description = "파일이나 폴더째 복사해서 들입니다",
                    onClick = { sendIntent(AudioAddIntent.OnClickOpenImportSheet) },
                    opensScreen = false,
                    footer = pcRow,
                )
            }
            uiState.importProgress?.let { progress ->
                ImportProgressView(
                    progress = progress,
                    onClickCancel = { sendIntent(AudioAddIntent.OnClickCancelImport) },
                )
            }
            CardRowGroup {
                CardRow(
                    icon = Icons.AutoMirrored.Rounded.MobileScreenShare,
                    title = "다른 폰과 옮기기",
                    onClick = { sendIntent(AudioAddIntent.OnClickPhoneTransfer) },
                )
            }
        }

        // 최근 추가에는 기간이 없어, 이것이 비면 라이브러리에 곡이 없는 것이다.
        if (uiState.recentlyAddedList?.isEmpty() == true) {
            EmptyStateView(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                icon = Icons.Rounded.LibraryMusic,
                title = "아직 담긴 곡이 없습니다",
                description = "위에서 가져올 곳을 골라 첫 곡을 담아 보세요",
            )
        }
        RecentShelfView(
            title = "최근 추가된 곡",
            itemList = uiState.recentlyAddedList.orEmpty(),
            onClickItem = { sendIntent(AudioAddIntent.OnClickRecentlyAdded(it)) },
        )
        RecentShelfView(
            title = "일주일 안에 고친 가사",
            itemList = uiState.recentlyLyricsEditedList,
            onClickItem = { sendIntent(AudioAddIntent.OnClickRecentlyLyricsEdited(it)) },
        )
        RecentShelfView(
            title = "일주일 안에 편집한 음원",
            itemList = uiState.recentlyAudioEditedList,
            onClickItem = { sendIntent(AudioAddIntent.OnClickRecentlyAudioEdited(it)) },
        )
        RecentShelfView(
            title = "일주일 안에 편집한 썸네일",
            itemList = uiState.recentlyThumbnailEditedList,
            onClickItem = { sendIntent(AudioAddIntent.OnClickRecentlyThumbnailEdited(it)) },
        )
    }
}

private val RECENT_CARD_TITLE_TOP_PADDING = 6.dp

@Composable
private fun RecentShelfView(
    title: String,
    itemList: List<RecentAudioMediaUiState>,
    onClickItem: (audioMediaId: Int) -> Unit,
) {
    if (itemList.isEmpty()) return
    Column {
        SectionHeader(text = title)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val cardWidth = recentShelfCardWidth(maxWidth)
            val twoLineTitleCardHeight = with(LocalDensity.current) {
                cardWidth + RECENT_SHELF_GAP + RECENT_CARD_TITLE_TOP_PADDING +
                    (MaterialTheme.typography.bodyMedium.lineHeight * 2).toDp() +
                    MaterialTheme.typography.bodySmall.lineHeight.toDp()
            }
            LazyRow(
                // 줄 높이는 보이는 카드에 맞춰진다. 잡아 두지 않으면 넘기다 두 줄 제목이 나올 때 아래가 밀린다.
                modifier = Modifier.heightIn(min = twoLineTitleCardHeight),
                // 카드 사이 간격은 카드가 안쪽 여백으로 반씩 갖는다. 밖에 두면 눌림 표시가 글자에 붙는다.
                contentPadding = PaddingValues(horizontal = RECENT_SHELF_START_PADDING - RECENT_SHELF_GAP / 2),
            ) {
                items(items = itemList, key = { it.id }) { item ->
                    RecentCardView(
                        modifier = Modifier.width(cardWidth + RECENT_SHELF_GAP),
                        item = item,
                        onClick = { onClickItem(item.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentCardView(
    item: RecentAudioMediaUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(RECENT_SHELF_GAP / 2),
    ) {
        AudioArtwork(
            imageFileFullPath = item.imageFileFullPath,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surface),
        )
        Text(
            modifier = Modifier.padding(top = RECENT_CARD_TITLE_TOP_PADDING),
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.description.isNotEmpty()) {
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// 클라우드에서 받으면 수십 초가 걸릴 수 있어 몇 개째인지와 멈출 길을 함께 보인다.
@Composable
private fun ImportProgressView(
    progress: ImportProgress,
    onClickCancel: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = "${progress.totalCount}개 중 ${progress.doneCount}개 가져옴",
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(
                enabled = !progress.isCancelRequested,
                onClick = onClickCancel,
                colors = JellyTubeButtonColors.text(),
            ) {
                Text(if (progress.isCancelRequested) "멈추는 중" else "멈추기")
            }
        }
        ProgressBar(modifier = Modifier.fillMaxWidth(), progress = progress.doneCount.toFloat() / progress.totalCount)
    }
}

@Preview
@Composable
private fun AudioAddViewPreview() {
    val recent = (1..5).map {
        RecentAudioMediaUiState(id = it, name = "곡 $it", imageFileFullPath = null, description = "오늘")
    }
    JellyTubeTheme {
        AudioAddView(
            uiState = AudioAddUiState(
                importProgress = ImportProgress(doneCount = 1, totalCount = 3),
                recentlyAddedList = recent,
                recentlyLyricsEditedList = recent.take(2),
            ),
            sendIntent = {},
        )
    }
}
