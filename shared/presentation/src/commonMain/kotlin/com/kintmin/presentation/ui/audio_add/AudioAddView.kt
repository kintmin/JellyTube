package com.kintmin.presentation.ui.audio_add

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MobileScreenShare
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.presentation.component.artwork.AudioArtwork
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistSelectorBottomSheet
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.designsystem.component.JellyTubeProgressIndicatorDefaults
import com.kintmin.presentation.component.core.list.EmptyStateView
import com.kintmin.designsystem.component.list.JellyTubeListItemDefaults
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
import com.kintmin.presentation.ui.audio_add.melody_shelf.MelodyShelfEvent
import com.kintmin.presentation.ui.audio_add.melody_shelf.MelodyShelfIntent
import com.kintmin.presentation.ui.audio_add.melody_shelf.MelodyShelfUiState
import com.kintmin.presentation.ui.audio_add.melody_shelf.MelodyShelfView
import com.kintmin.presentation.ui.audio_add.melody_shelf.MelodyShelfViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AudioAddView(
    navigateToFileShareReceive: () -> Unit,
    navigateToDataMigrationReceive: () -> Unit,
    navigateToDataMigrationSend: () -> Unit,
    navigateToDeviceSave: () -> Unit,
    navigateToChordStudio: (startsFromTheme: Boolean) -> Unit,
    navigateToEarTraining: () -> Unit,
    navigateToPlaylistTrack: (playlistId: Int, audioMediaId: Int, isBasePlaylist: Boolean) -> Unit,
    navigateToLyricsEdit: (audioMediaId: Int) -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
    navigateToMelodyEdit: (projectId: Int) -> Unit,
    navigateToThumbnailEdit: (audioMediaId: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<AudioAddViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val melodyShelfViewModel = koinViewModel<MelodyShelfViewModel>()
    val melodyShelf by melodyShelfViewModel.uiState.collectAsState()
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
                AudioAddEvent.NavigateToDataMigrationReceive -> navigateToDataMigrationReceive()
                AudioAddEvent.NavigateToDataMigrationSend -> navigateToDataMigrationSend()
                AudioAddEvent.NavigateToDeviceSave -> navigateToDeviceSave()
                is AudioAddEvent.NavigateToChordStudio -> navigateToChordStudio(event.startsFromTheme)
                AudioAddEvent.NavigateToEarTraining -> navigateToEarTraining()
                is AudioAddEvent.NavigateToPlaylistTrack ->
                    navigateToPlaylistTrack(event.playlistId, event.audioMediaId, event.isBasePlaylist)
                is AudioAddEvent.NavigateToLyricsEdit -> navigateToLyricsEdit(event.audioMediaId)
                is AudioAddEvent.NavigateToAudioEdit -> navigateToAudioEdit(event.audioMediaId)
                is AudioAddEvent.NavigateToThumbnailEdit -> navigateToThumbnailEdit(event.audioMediaId)
                is AudioAddEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    LaunchedEffect(Unit) {
        melodyShelfViewModel.eventFlow.collect { event ->
            when (event) {
                is MelodyShelfEvent.NavigateToMelodyEdit -> navigateToMelodyEdit(event.projectId)
                is MelodyShelfEvent.ShowToast -> toaster.show(event.message)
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
        melodyShelf = melodyShelf,
        sendIntent = viewModel::sendIntent,
        sendMelodyShelfIntent = melodyShelfViewModel::sendIntent,
        modifier = modifier,
    )
}

@Composable
fun AudioAddView(
    uiState: AudioAddUiState,
    melodyShelf: MelodyShelfUiState,
    sendIntent: (AudioAddIntent) -> Unit,
    sendMelodyShelfIntent: (MelodyShelfIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uiState.isImportPlaylistBottomSheetVisible) {
        DownloadPlaylistSelectorBottomSheet(
            playlistList = uiState.selectablePlaylistList,
            onSelectPlaylist = { sendIntent(AudioAddIntent.OnSelectImportPlaylist(it)) },
            onDismissRequest = { sendIntent(AudioAddIntent.OnDismissImportPlaylistBottomSheet) },
            onCreatePlaylist = { sendIntent(AudioAddIntent.OnCreateImportPlaylist(it)) },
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
    if (uiState.isPhoneTransferBottomSheetVisible) {
        PhoneTransferBottomSheet(sendIntent = sendIntent)
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = screenHorizontalMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isDeviceAudioLibrarySupported) {
                ImportFileCardView(
                    title = "기기 음악 가져오기",
                    description = "폴더째 등록하거나 파일을 직접 고릅니다",
                    onClick = { sendIntent(AudioAddIntent.OnClickImportDeviceAudio) },
                )
            } else {
                ImportFileCardView(
                    title = "음악 가져오기",
                    description = "파일이나 폴더째 복사해서 들입니다",
                    onClick = { sendIntent(AudioAddIntent.OnClickOpenImportSheet) },
                )
            }
            uiState.importProgress?.let { progress ->
                ImportProgressView(
                    progress = progress,
                    onClickCancel = { sendIntent(AudioAddIntent.OnClickCancelImport) },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EntryCardView(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Computer,
                    title = "PC에서 받기",
                    onClick = { sendIntent(AudioAddIntent.OnClickFileShareReceive) },
                )
                EntryCardView(
                    modifier = Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Rounded.MobileScreenShare,
                    title = "다른 폰과 옮기기",
                    onClick = { sendIntent(AudioAddIntent.OnClickPhoneTransfer) },
                )
            }
            EntryCardView(
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.Alarm,
                title = "알람음 및 벨소리로 쓰기",
                onClick = { sendIntent(AudioAddIntent.OnClickDeviceSave) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EntryCardView(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Palette,
                    title = "테마로 곡 만들기",
                    onClick = { sendIntent(AudioAddIntent.OnClickThemeSong) },
                )
                EntryCardView(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Interests,
                    title = "화음 만들기",
                    onClick = { sendIntent(AudioAddIntent.OnClickChordStudio) },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EntryCardView(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Piano,
                    title = "멜로디 만들기",
                    onClick = { sendMelodyShelfIntent(MelodyShelfIntent.OnClickCreate) },
                )
                EntryCardView(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Hearing,
                    title = "음감 테스트",
                    onClick = { sendIntent(AudioAddIntent.OnClickEarTraining) },
                )
            }
        }

        MelodyShelfView(uiState = melodyShelf, sendIntent = sendMelodyShelfIntent)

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

@Composable
private fun ImportFileCardView(
    title: String,
    description: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Icon(imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun EntryCardView(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
            )
        }
    }
}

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
            LazyRow(
                contentPadding = PaddingValues(horizontal = RECENT_SHELF_START_PADDING),
                horizontalArrangement = Arrangement.spacedBy(RECENT_SHELF_GAP),
            ) {
                items(items = itemList, key = { it.id }) { item ->
                    RecentCardView(
                        modifier = Modifier.width(cardWidth),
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
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
    ) {
        AudioArtwork(
            imageFileFullPath = item.imageFileFullPath,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.small),
        )
        Text(
            modifier = Modifier.padding(top = 6.dp),
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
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

@Composable
private fun PhoneTransferBottomSheet(sendIntent: (AudioAddIntent) -> Unit) {
    JellyTubeBottomSheet(onDismissRequest = { sendIntent(AudioAddIntent.OnDismissPhoneTransferBottomSheet) }) {
        Column {
            Text(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                text = "다른 폰과 옮기기",
                style = MaterialTheme.typography.titleLarge,
            )
            listOf(
                Triple(Icons.Rounded.Upload, "이 폰의 곡을 보내기", AudioAddIntent.OnSelectPhoneTransferSend),
                Triple(Icons.Rounded.Download, "다른 폰의 곡을 받기", AudioAddIntent.OnSelectPhoneTransferReceive),
            ).forEach { (icon, title, intent) ->
                ListItem(
                    modifier = Modifier.clickable { sendIntent(intent) },
                    leadingContent = { Icon(imageVector = icon, contentDescription = null) },
                    headlineContent = { Text(title) },
                    colors = JellyTubeListItemDefaults.colors(),
                )
            }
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
        LinearProgressIndicator(
            color = JellyTubeProgressIndicatorDefaults.color,
            modifier = Modifier.fillMaxWidth(),
            progress = { progress.doneCount.toFloat() / progress.totalCount },
        )
    }
}

@Preview
@Composable
private fun AudioAddViewPreview() {
    val recent = (1..5).map {
        RecentAudioMediaUiState(id = it, name = "곡 $it", imageFileFullPath = null, description = "가수 · 오늘")
    }
    JellyTubeTheme {
        AudioAddView(
            uiState = AudioAddUiState(
                importProgress = ImportProgress(doneCount = 1, totalCount = 3),
                recentlyAddedList = recent,
                recentlyLyricsEditedList = recent.take(2),
            ),
            melodyShelf = MelodyShelfUiState(),
            sendIntent = {},
            sendMelodyShelfIntent = {},
        )
    }
}
