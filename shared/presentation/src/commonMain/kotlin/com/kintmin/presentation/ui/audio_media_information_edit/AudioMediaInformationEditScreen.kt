package com.kintmin.presentation.ui.audio_media_information_edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kintmin.domain.audio_media.rule.AudioMediaTextLimit
import com.kintmin.domain.common.flattenNewlines
import com.kintmin.presentation.component.artwork.EditableArtwork
import com.kintmin.presentation.component.artwork.fittedArtworkHeight
import com.kintmin.presentation.component.core.AccentTextButton
import com.kintmin.presentation.component.core.DeleteFileAction
import com.kintmin.presentation.component.core.JellyTubeBottomSheet
import com.kintmin.presentation.component.core.keepScrollInsideSheet
import com.kintmin.presentation.component.core.list.SectionHeader
import com.kintmin.presentation.component.core.text_field.UnderlineTextField
import com.kintmin.presentation.component.core.top_app_bar.DetailTopAppBar
import com.kintmin.designsystem.theme.JellyTubeTheme
import com.kintmin.designsystem.theme.screenHorizontalMargin
import com.kintmin.presentation.layout.SideColumnWidth
import com.kintmin.presentation.layout.imeAwareContentWindowInsets
import com.kintmin.presentation.layout.isLandscapeWindow
import com.kintmin.presentation.platform.picker.rememberImagePicker
import com.kintmin.presentation.platform.rememberToaster
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaActionRowView
import com.kintmin.presentation.ui.audio_media_detail.view.AudioMediaActionUnlinkButton
import com.kintmin.presentation.ui.audio_media_information_edit.dialog.RemoveLinkedPlaylistDialog
import com.kintmin.presentation.ui.playlist_edit.dialog.DeleteFullAudioMediaListDialog
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AudioMediaInformationEditScreen(
    navigateToBack: () -> Unit,
    navigateAfterDelete: () -> Unit,
    navigateToThumbnailEdit: (audioMediaId: Int) -> Unit,
) {
    val mainViewModel = koinViewModel<AudioMediaInformationEditViewModel>()

    val data by mainViewModel.uiState.collectAsState()
    val toaster = rememberToaster()
    val imagePicker = rememberImagePicker { imageData ->
        mainViewModel.sendIntent(AudioMediaInformationEditIntent.OnPickAudioMediaImage(imageData))
    }

    LaunchedEffect(Unit) {
        mainViewModel.eventFlow.collect { event ->
            when (event) {
                AudioMediaInformationEditEvent.OnDeleted -> navigateAfterDelete()
                is AudioMediaInformationEditEvent.ShowToast -> toaster.show(event.message)
            }
        }
    }

    AudioMediaInformationEditScreen(
        navigateToBack = navigateToBack,
        onClickPickImage = { imagePicker.launch() },
        onClickEditThumbnail = { navigateToThumbnailEdit(data.audioMediaId) },
        data = data,
        sendIntent = mainViewModel::sendIntent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioMediaInformationEditScreen(
    navigateToBack: () -> Unit,
    onClickPickImage: () -> Unit,
    onClickEditThumbnail: () -> Unit,
    data: AudioMediaInformationEditUiState,
    sendIntent: (AudioMediaInformationEditIntent) -> Unit,
) {
    var audioMediaName by remember { mutableStateOf(data.audioMediaName) }
    var artist by remember { mutableStateOf(data.artist) }
    var audioMediaDescription by remember { mutableStateOf(data.audioMediaDescription) }
    // 제목은 DB 에서 첫 프레임 뒤에 도착한다. 그 전의 빈 값을 오류로 그리지 않게, 직접 고친 뒤에만 알린다.
    var hasEditedName by remember { mutableStateOf(false) }
    val isNameError = hasEditedName && audioMediaName.isEmpty()
    var removingPlaylist by remember { mutableStateOf<AudioMediaInformationEditUiState.Playlist?>(null) }
    var isShowDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(data.audioMediaName.isEmpty()) {
        audioMediaName = data.audioMediaName
        artist = data.artist
        audioMediaDescription = data.audioMediaDescription
    }

    DeleteFullAudioMediaListDialog(
        isShow = isShowDeleteDialog,
        onDismiss = { isShowDeleteDialog = false },
        selectedMediaCount = 1,
        deleteAudioMediaList = { sendIntent(AudioMediaInformationEditIntent.OnClickDeleteAudioMedia) },
        audioMediaName = data.audioMediaName,
        deviceCount = if (data.isDeviceAudio) 1 else 0,
        redownloadableCount = if (data.isRedownloadable) 1 else 0,
        melodyProjectCount = if (data.hasMelodyProject) 1 else 0,
        isSecret = data.isSecret,
    )

    removingPlaylist?.let { playlist ->
        RemoveLinkedPlaylistDialog(
            showDialog = true,
            onDismiss = { removingPlaylist = null },
            playlistName = playlist.playlistName,
            removeFromPlaylist = {
                sendIntent(AudioMediaInformationEditIntent.OnClickDeleteLinkedPlaylist(playlist.playlistId))
            },
        )
    }

    if (data.isAddPlaylistBottomSheetVisible) {
        AddPlaylistBottomSheet(
            playlists = data.selectablePlaylists,
            onClickPlaylist = { playlistId ->
                sendIntent(AudioMediaInformationEditIntent.OnClickAddLinkedPlaylist(playlistId))
            },
            onDismissRequest = {
                sendIntent(AudioMediaInformationEditIntent.OnDismissAddPlaylistBottomSheet)
            },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = imeAwareContentWindowInsets,
        topBar = {
            DetailTopAppBar(
                title = "음원 정보 수정",
                onClickBack = { navigateToBack() },
                actions = {
                    DeleteFileAction(
                        isDeleting = data.isDeleting,
                        onClick = { isShowDeleteDialog = true },
                    )
                },
            )
        },
    ) { innerPadding ->
        val artwork: @Composable (Modifier) -> Unit = { modifier ->
            EditableArtwork(
                imageFileFullPath = data.imageFileFullPath,
                isCustomImage = data.isCustomImage,
                hasEditedThumbnail = data.hasEditedThumbnail,
                onClickPickImage = onClickPickImage,
                onClickEditThumbnail = onClickEditThumbnail,
                onClickResetImage = {
                    sendIntent(AudioMediaInformationEditIntent.OnClickResetAudioMediaImage)
                },
                modifier = modifier.background(MaterialTheme.colorScheme.surface),
                fitAspectRatio = data.imageAspectRatio,
                fitToImage = true,
            )
        }
        val infoItems: LazyListScope.() -> Unit = {
            item {
                Column(modifier = Modifier.padding(horizontal = screenHorizontalMargin)) {
                    UnderlineTextField(
                        label = "제목",
                        value = audioMediaName,
                        onValueChange = { input ->
                            val newText = input.flattenNewlines()
                            audioMediaName = newText
                            hasEditedName = true
                            if (newText.isNotEmpty()) {
                                sendIntent(AudioMediaInformationEditIntent.OnAudioMediaNameChanged(newText))
                            }
                        },
                        textStyle = MaterialTheme.typography.titleMedium,
                        placeholder = "제목 입력",
                        maxLength = AudioMediaTextLimit.MAX_NAME_LENGTH,
                        singleLine = false,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        errorMessage = if (isNameError) "제목을 입력해 주세요. 비워 두면 이전 제목이 남습니다." else null,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    UnderlineTextField(
                        label = "아티스트",
                        value = artist,
                        onValueChange = { input ->
                            val newText = input.flattenNewlines()
                            artist = newText
                            sendIntent(AudioMediaInformationEditIntent.OnAudioMediaArtistChanged(newText))
                        },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        placeholder = "아티스트 추가",
                        maxLength = AudioMediaTextLimit.MAX_ARTIST_LENGTH,
                        singleLine = false,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(24.dp))
                SectionHeader(
                    text = "연결된 플레이리스트",
                    action = {
                        AccentTextButton(
                            text = "추가",
                            onClick = { sendIntent(AudioMediaInformationEditIntent.OnClickShowAddPlaylistBottomSheet) },
                            icon = Icons.Rounded.Add,
                        )
                    },
                )
            }
            items(
                count = data.playlists.size,
                key = { index -> data.playlists[index].playlistId },
            ) { index ->
                val playlistData = data.playlists[index]
                AudioMediaActionRowView(
                    icon = if (playlistData.isBasePlaylist) Icons.Rounded.Folder else Icons.Rounded.LibraryMusic,
                    title = playlistData.playlistName,
                    onClick = null,
                    trailing = if (playlistData.isBasePlaylist) {
                        null
                    } else {
                        {
                            AudioMediaActionUnlinkButton(
                                contentDescription = "${playlistData.playlistName}에서 빼기",
                                onClick = { removingPlaylist = playlistData },
                            )
                        }
                    },
                )
            }
            item {
                HorizontalDivider(
                    modifier = Modifier.padding(top = 24.dp, start = 16.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                UnderlineTextField(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
                    label = "설명",
                    value = audioMediaDescription,
                    onValueChange = { newText ->
                        audioMediaDescription = newText
                        sendIntent(AudioMediaInformationEditIntent.OnAudioMediaDescriptionChanged(newText))
                    },
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = "설명 추가",
                    maxLength = AudioMediaTextLimit.MAX_DESCRIPTION_LENGTH,
                    singleLine = false,
                )
            }
        }

        if (isLandscapeWindow()) {
            // 폭에 맞춘 그림이 가로에서는 화면 높이를 넘겨 입력칸을 밀어내므로 왼쪽 기둥에 세운다.
            val layoutDirection = LocalLayoutDirection.current
            Row(
                modifier = Modifier
                    .padding(
                        start = innerPadding.calculateStartPadding(layoutDirection),
                        top = innerPadding.calculateTopPadding(),
                        end = innerPadding.calculateEndPadding(layoutDirection),
                    )
                    .fillMaxSize(),
            ) {
                artwork(
                    Modifier
                        .width(SideColumnWidth)
                        .fillMaxHeight(),
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // 키보드는 입력칸이 있는 오른쪽 단만 줄인다. 그림까지 줄이면 키보드를 열 때마다 그림이 다시 맞춰진다.
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                    contentPadding = PaddingValues(top = 16.dp),
                    content = infoItems,
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            item {
                BoxWithConstraints {
                    artwork(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .height(fittedArtworkHeight(maxWidth, data.imageAspectRatio)),
                    )
                }
            }
            infoItems()
        }
    }
}

@Composable
private fun AddPlaylistBottomSheet(
    playlists: List<AudioMediaInformationEditUiState.Playlist>,
    onClickPlaylist: (playlistId: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    JellyTubeBottomSheet(onDismissRequest = onDismissRequest) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().keepScrollInsideSheet(),
        ) {
            if (playlists.isEmpty()) {
                item {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        text = "추가할 수 있는 플레이리스트가 없습니다.",
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                items(
                    items = playlists,
                    key = { item -> item.playlistId },
                ) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clickable { onClickPlaylist(item.playlistId) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = item.playlistName)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun AudioMediaInformationEditScreenPreview() {
    JellyTubeTheme {
        AudioMediaInformationEditScreen(
            navigateToBack = {},
            onClickPickImage = {},
            onClickEditThumbnail = {},
            data = AudioMediaInformationEditUiState.getMock(),
            sendIntent = {},
        )
    }
}
