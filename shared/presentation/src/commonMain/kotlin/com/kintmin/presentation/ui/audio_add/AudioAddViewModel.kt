package com.kintmin.presentation.ui.audio_add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.DeviceAudioFolder
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration
import com.kintmin.domain.audio_media.usecase.FetchDeviceAudioFoldersUseCase
import com.kintmin.domain.audio_media.usecase.FetchPickedFolderAudioUseCase
import com.kintmin.domain.audio_media.usecase.FetchRecentAudioMediaFlowUseCase
import com.kintmin.domain.audio_media.usecase.RegisterDeviceAudioUseCase
import com.kintmin.domain.audio_track.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.audio_track.usecase.GetFirstLandedPlaylistUseCase
import com.kintmin.domain.audio_track.usecase.UpdatePlaylistIdOnDownloadUseCase
import com.kintmin.domain.audio_track.usecase.UpdateShouldInsertAtTopOnDownloadUseCase
import com.kintmin.domain.common.todayLocalDate
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.toMediaControlData
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistUiState
import com.kintmin.presentation.ui.audio_add.relativeDateLabel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

class AudioAddViewModel(
    fetchShouldInsertAtTopOnDownloadFlowUseCase: FetchShouldInsertAtTopOnDownloadFlowUseCase,
    fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
    fetchRecentAudioMediaFlowUseCase: FetchRecentAudioMediaFlowUseCase,
    private val updateShouldInsertAtTopOnDownloadUseCase: UpdateShouldInsertAtTopOnDownloadUseCase,
    private val updatePlaylistIdOnDownloadUseCase: UpdatePlaylistIdOnDownloadUseCase,
    private val registerDeviceAudioUseCase: RegisterDeviceAudioUseCase,
    private val fetchDeviceAudioFoldersUseCase: FetchDeviceAudioFoldersUseCase,
    private val fetchPickedFolderAudioUseCase: FetchPickedFolderAudioUseCase,
    private val getFirstLandedPlaylistUseCase: GetFirstLandedPlaylistUseCase,
    private val addNewPlaylistUseCase: AddNewPlaylistUseCase,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val isPlaylistIdOnDownloadBottomSheetVisible = MutableStateFlow(false)
    private val isImportPlaylistBottomSheetVisible = MutableStateFlow(false)
    private val isPhoneTransferBottomSheetVisible = MutableStateFlow(false)
    private val isImportBottomSheetVisible = MutableStateFlow(false)
    private val deviceFolderList = MutableStateFlow<List<DeviceAudioFolder>>(emptyList())
    private val importProgress = MutableStateFlow<ImportProgress?>(null)
    private val eventChannel = Channel<AudioAddEvent>(Channel.BUFFERED)
    val eventFlow: Flow<AudioAddEvent> = eventChannel.receiveAsFlow()

    private var pendingImport: PendingImport? = null

    private val isSheetVisibleFlow = combine(
        isPlaylistIdOnDownloadBottomSheetVisible,
        isImportPlaylistBottomSheetVisible,
        isPhoneTransferBottomSheetVisible,
        isImportBottomSheetVisible,
        deviceFolderList,
    ) { isTargetSheetVisible, isImportPlaylistSheetVisible, isPhoneTransferSheetVisible, isImportSheetVisible, folders ->
        AudioAddUiState(
            isPlaylistIdOnDownloadBottomSheetVisible = isTargetSheetVisible,
            isImportPlaylistBottomSheetVisible = isImportPlaylistSheetVisible,
            isPhoneTransferBottomSheetVisible = isPhoneTransferSheetVisible,
            isImportBottomSheetVisible = isImportSheetVisible,
            deviceFolderList = folders.map { DeviceFolderUiState(path = it.path, audioCount = it.audioUris.size) },
        )
    }

    val uiState: StateFlow<AudioAddUiState> = combine(
        fetchShouldInsertAtTopOnDownloadFlowUseCase(),
        fetchDownloadTargetPlaylistsFlowUseCase(),
        isSheetVisibleFlow,
        importProgress,
        // 일주일의 경계는 구독할 때마다 다시 잡는다. 메인 화면의 ViewModel 은 앱이 떠 있는 내내 산다.
        flow { emitAll(fetchRecentAudioMediaFlowUseCase()) },
    ) { shouldInsertAtTopOnDownload, downloadTarget, sheetState, progress, recent ->
        val today = todayLocalDate()
        val selectablePlaylistList = downloadTarget.selectable.map { playlist ->
            DownloadPlaylistUiState(
                id = playlist.id,
                name = if (playlist.type == PlaylistType.UNCATEGORIZED) PlaylistType.UNCATEGORIZED.defaultName else playlist.name,
                isSelected = playlist.id == downloadTarget.targetId,
            )
        }
        sheetState.copy(
            shouldInsertAtTopOnDownload = shouldInsertAtTopOnDownload,
            playlistIdOnDownloadName = selectablePlaylistList.firstOrNull { it.isSelected }?.name
                ?: PlaylistType.UNCATEGORIZED.defaultName,
            selectablePlaylistList = selectablePlaylistList,
            importProgress = progress,
            recentlyAddedList = recent.added.map { it.toRecentUiState(it.createdTime, today) },
            recentlyLyricsEditedList = recent.lyricsEdited.map { it.toRecentUiState(it.lyricsEditedTime, today) },
            recentlyAudioEditedList = recent.audioEdited.map { it.toRecentUiState(it.audioEditedTime, today) },
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AudioAddUiState(),
    )

    private val intents = Channel<AudioAddIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: AudioAddIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: AudioAddIntent) {
        when (intent) {
            is AudioAddIntent.OnSelectInsertAtTopOnDownload -> updateShouldInsertAtTopOnDownload(intent.value)
            AudioAddIntent.OnClickPlaylistIdOnDownload -> isPlaylistIdOnDownloadBottomSheetVisible.value = true
            AudioAddIntent.OnDismissPlaylistIdOnDownloadBottomSheet -> isPlaylistIdOnDownloadBottomSheetVisible.value = false
            is AudioAddIntent.OnSelectPlaylistIdOnDownload -> updatePlaylistIdOnDownload(intent.playlistId)
            is AudioAddIntent.OnCreatePlaylistIdOnDownload -> createPlaylist(
                title = intent.title,
                onCreated = ::updatePlaylistIdOnDownload,
                onFailed = { isPlaylistIdOnDownloadBottomSheetVisible.value = false },
            )
            AudioAddIntent.OnClickImportAudio -> {
                isImportBottomSheetVisible.value = false
                if (importProgress.value == null) send(AudioAddEvent.LaunchAudioFilePicker)
            }
            AudioAddIntent.OnClickOpenImportSheet -> {
                if (importProgress.value == null) isImportBottomSheetVisible.value = true
            }
            AudioAddIntent.OnClickImportFolder -> {
                isImportBottomSheetVisible.value = false
                if (importProgress.value == null) send(AudioAddEvent.LaunchAudioFolderPicker)
            }
            is AudioAddIntent.OnAudioFolderSelected -> loadPickedFolder(intent.folderId)
            is AudioAddIntent.OnAudioFilesSelected -> {
                if (intent.uriStrings.isEmpty() || importProgress.value != null) return
                pendingImport = PendingImport(intent.uriStrings, isDeviceFolder = false)
                isImportPlaylistBottomSheetVisible.value = true
            }
            is AudioAddIntent.OnSelectImportPlaylist -> importPending(intent.playlistId)
            is AudioAddIntent.OnCreateImportPlaylist -> createPlaylist(
                title = intent.title,
                onCreated = ::importPending,
                onFailed = {
                    pendingImport = null
                    isImportPlaylistBottomSheetVisible.value = false
                },
            )
            AudioAddIntent.OnDismissImportPlaylistBottomSheet -> {
                pendingImport = null
                isImportPlaylistBottomSheetVisible.value = false
            }
            AudioAddIntent.OnClickImportDeviceAudio -> {
                if (importProgress.value == null) send(AudioAddEvent.RequestDeviceAudioPermission)
            }
            AudioAddIntent.OnDeviceAudioPermissionGranted -> loadDeviceFolders()
            is AudioAddIntent.OnSelectDeviceFolder -> {
                val folder = deviceFolderList.value.firstOrNull { it.path == intent.path } ?: return
                isImportBottomSheetVisible.value = false
                pendingImport = PendingImport(folder.audioUris, isDeviceFolder = true)
                isImportPlaylistBottomSheetVisible.value = true
            }
            AudioAddIntent.OnDismissImportBottomSheet -> isImportBottomSheetVisible.value = false
            AudioAddIntent.OnClickCancelImport -> importProgress.update { it?.copy(isCancelRequested = true) }
            AudioAddIntent.OnClickFileShareReceive -> send(AudioAddEvent.NavigateToFileShareReceive)
            AudioAddIntent.OnClickPhoneTransfer -> isPhoneTransferBottomSheetVisible.value = true
            AudioAddIntent.OnDismissPhoneTransferBottomSheet -> isPhoneTransferBottomSheetVisible.value = false
            AudioAddIntent.OnSelectPhoneTransferSend -> {
                isPhoneTransferBottomSheetVisible.value = false
                send(AudioAddEvent.NavigateToDataMigrationSend)
            }
            AudioAddIntent.OnSelectPhoneTransferReceive -> {
                isPhoneTransferBottomSheetVisible.value = false
                send(AudioAddEvent.NavigateToDataMigrationReceive)
            }
            AudioAddIntent.OnClickDeviceSave -> send(AudioAddEvent.NavigateToDeviceSave)
            is AudioAddIntent.OnClickRecentlyAdded -> navigateToFirstLandedPlaylist(intent.audioMediaId)
            is AudioAddIntent.OnClickRecentlyLyricsEdited -> send(AudioAddEvent.NavigateToLyricsEdit(intent.audioMediaId))
            is AudioAddIntent.OnClickRecentlyAudioEdited -> send(AudioAddEvent.NavigateToAudioEdit(intent.audioMediaId))
        }
    }

    // 폴더를 못 읽어도 시트는 연다. 파일을 직접 고르는 길이 그 안에 있다.
    private fun loadDeviceFolders() {
        viewModelScope.launch {
            deviceFolderList.value = fetchDeviceAudioFoldersUseCase()
                .onFailure { eventChannel.send(AudioAddEvent.ShowToast("기기 음원 목록을 읽지 못했습니다.")) }
                .getOrDefault(emptyList())
            isImportBottomSheetVisible.value = true
        }
    }

    private fun loadPickedFolder(folderId: String) {
        if (importProgress.value != null) return
        viewModelScope.launch {
            fetchPickedFolderAudioUseCase(folderId)
                .onSuccess { audioList ->
                    if (audioList.isEmpty()) {
                        eventChannel.send(AudioAddEvent.ShowToast("폴더에 들일 수 있는 음원이 없습니다."))
                    } else {
                        pendingImport = PendingImport(audioList, isDeviceFolder = false)
                        isImportPlaylistBottomSheetVisible.value = true
                    }
                }
                .onFailure { eventChannel.send(AudioAddEvent.ShowToast(it.message ?: "폴더를 읽지 못했습니다.")) }
        }
    }

    private fun createPlaylist(title: String, onCreated: (playlistId: Int) -> Unit, onFailed: () -> Unit) {
        viewModelScope.launch {
            addNewPlaylistUseCase(title)
                .onSuccess(onCreated)
                .onFailure {
                    onFailed()
                    eventChannel.send(AudioAddEvent.ShowToast("플레이리스트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."))
                }
        }
    }

    // 취소는 파일 사이에서만 받는다. 파일 하나를 들이는 중에 끊으면 반쯤 들어온 곡이 남을 수 있다.
    private fun importPending(playlistId: Int) {
        val pending = pendingImport
        pendingImport = null
        isImportPlaylistBottomSheetVisible.value = false
        if (pending == null || pending.uriStrings.isEmpty() || importProgress.value != null) return

        importProgress.value = ImportProgress(doneCount = 0, totalCount = pending.uriStrings.size)
        viewModelScope.launch {
            val tally = ImportTally()
            var isCancelled = false

            for (uriString in pending.uriStrings) {
                if (importProgress.value?.isCancelRequested == true) {
                    isCancelled = true
                    break
                }
                registerDeviceAudioUseCase(uriString, playlistIdOverride = playlistId, isPickedFile = !pending.isDeviceFolder)
                    .onSuccess(tally::count)
                    // 큐는 옛 주소를 들고 있어, 바꾸지 않으면 다음 차례에 다시 끊긴 곡으로 기록된다.
                    .onSuccess { if (it is DeviceAudioRegistration.Relinked) replaceQueuedItem(it.relinked) }
                    .onFailure(tally::fail)
                importProgress.update { it?.copy(doneCount = it.doneCount + 1) }
            }
            importProgress.value = null

            tally.summary(isCancelled)?.let { eventChannel.send(AudioAddEvent.ShowToast(it)) }
            tally.errorList.distinct().forEach { error ->
                eventChannel.send(AudioAddEvent.ShowToast(error))
            }
        }
    }

    private fun replaceQueuedItem(audioMedia: AudioMedia) {
        playbackController.tryReplaceMediaItem(mediaId = audioMedia.id, mediaItem = audioMedia.toMediaControlData())
    }

    private fun navigateToFirstLandedPlaylist(audioMediaId: Int) {
        viewModelScope.launch {
            val playlist = getFirstLandedPlaylistUseCase(audioMediaId).getOrNull()
            if (playlist == null) {
                eventChannel.send(AudioAddEvent.ShowToast("곡이 담긴 플레이리스트를 찾지 못했습니다."))
                return@launch
            }
            eventChannel.send(
                AudioAddEvent.NavigateToPlaylistTrack(
                    playlistId = playlist.id,
                    audioMediaId = audioMediaId,
                    isBasePlaylist = playlist.isBasePlaylist,
                )
            )
        }
    }

    private fun send(event: AudioAddEvent) {
        viewModelScope.launch { eventChannel.send(event) }
    }

    private fun updateShouldInsertAtTopOnDownload(value: Boolean) {
        viewModelScope.launch { updateShouldInsertAtTopOnDownloadUseCase(value) }
    }

    private fun updatePlaylistIdOnDownload(playlistId: Int) {
        viewModelScope.launch {
            updatePlaylistIdOnDownloadUseCase(playlistId)
            isPlaylistIdOnDownloadBottomSheetVisible.value = false
        }
    }
}

private class PendingImport(val uriStrings: List<String>, val isDeviceFolder: Boolean)

private fun AudioMedia.toRecentUiState(time: LocalDateTime?, today: LocalDate) = RecentAudioMediaUiState(
    id = id,
    name = name,
    imageFileFullPath = displayImageFileFullPath,
    description = listOfNotNull(
        artist.ifBlank { null },
        time?.let { relativeDateLabel(it.date, today) },
    ).joinToString(" · "),
)
