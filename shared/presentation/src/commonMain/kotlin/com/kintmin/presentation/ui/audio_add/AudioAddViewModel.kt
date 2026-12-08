package com.kintmin.presentation.ui.audio_add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.app_setting.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.app_setting.usecase.UpdatePlaylistIdOnDownloadUseCase
import com.kintmin.domain.app_setting.usecase.UpdateShouldInsertAtTopOnDownloadUseCase
import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.usecase.FetchRecentAudioMediaFlowUseCase
import com.kintmin.domain.audio_media.usecase.ImportSharedAudioMediaUseCase
import com.kintmin.domain.audio_track.usecase.GetFirstLandedPlaylistUseCase
import com.kintmin.domain.extension.todayLocalDate
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.common.DownloadPlaylistUiState
import com.kintmin.presentation.ui.common.relativeDateLabel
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
    private val importSharedAudioMediaUseCase: ImportSharedAudioMediaUseCase,
    private val getFirstLandedPlaylistUseCase: GetFirstLandedPlaylistUseCase,
) : ViewModel() {

    private val isPlaylistIdOnDownloadBottomSheetVisible = MutableStateFlow(false)
    private val isImportPlaylistBottomSheetVisible = MutableStateFlow(false)
    private val isPhoneTransferBottomSheetVisible = MutableStateFlow(false)
    private val importProgress = MutableStateFlow<ImportProgress?>(null)
    private val eventChannel = Channel<AudioAddEvent>(Channel.BUFFERED)
    val eventFlow: Flow<AudioAddEvent> = eventChannel.receiveAsFlow()

    private var pendingImportUriStringList: List<String> = emptyList()

    private val isSheetVisibleFlow = combine(
        isPlaylistIdOnDownloadBottomSheetVisible,
        isImportPlaylistBottomSheetVisible,
        isPhoneTransferBottomSheetVisible,
    ) { isTargetSheetVisible, isImportSheetVisible, isPhoneTransferSheetVisible ->
        AudioAddUiState(
            isPlaylistIdOnDownloadBottomSheetVisible = isTargetSheetVisible,
            isImportPlaylistBottomSheetVisible = isImportSheetVisible,
            isPhoneTransferBottomSheetVisible = isPhoneTransferSheetVisible,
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
            AudioAddIntent.OnClickImportAudio -> {
                if (importProgress.value == null) send(AudioAddEvent.LaunchAudioFilePicker)
            }
            is AudioAddIntent.OnAudioFilesSelected -> {
                if (intent.uriStrings.isEmpty() || importProgress.value != null) return
                pendingImportUriStringList = intent.uriStrings
                isImportPlaylistBottomSheetVisible.value = true
            }
            is AudioAddIntent.OnSelectImportPlaylist -> importPendingAudioFiles(intent.playlistId)
            AudioAddIntent.OnDismissImportPlaylistBottomSheet -> {
                pendingImportUriStringList = emptyList()
                isImportPlaylistBottomSheetVisible.value = false
            }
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

    // 취소는 파일 사이에서만 받는다. 파일 하나를 들이는 중에 끊으면 반쯤 들어온 곡이 남을 수 있다.
    private fun importPendingAudioFiles(playlistId: Int) {
        val uriStringList = pendingImportUriStringList
        pendingImportUriStringList = emptyList()
        isImportPlaylistBottomSheetVisible.value = false
        if (uriStringList.isEmpty() || importProgress.value != null) return

        importProgress.value = ImportProgress(doneCount = 0, totalCount = uriStringList.size)
        viewModelScope.launch {
            var successCount = 0
            var isCancelled = false
            val errorList = mutableListOf<String>()

            for (uriString in uriStringList) {
                if (importProgress.value?.isCancelRequested == true) {
                    isCancelled = true
                    break
                }
                importSharedAudioMediaUseCase(uriString, playlistIdOverride = playlistId)
                    .onSuccess { successCount++ }
                    .onFailure { throwable ->
                        errorList += when (throwable) {
                            is AlreadyDownloadedMedia -> "이미 저장된 파일입니다."
                            else -> throwable.message ?: "알 수 없는 오류"
                        }
                    }
                importProgress.update { it?.copy(doneCount = it.doneCount + 1) }
            }
            importProgress.value = null

            when {
                isCancelled -> eventChannel.send(AudioAddEvent.ShowToast("가져오기를 멈췄습니다. ${successCount}개 파일을 가져왔습니다."))
                successCount > 0 -> eventChannel.send(AudioAddEvent.ShowToast("${successCount}개 파일을 가져왔습니다."))
            }
            errorList.distinct().forEach { error ->
                eventChannel.send(AudioAddEvent.ShowToast(error))
            }
        }
    }

    private fun navigateToFirstLandedPlaylist(audioMediaId: Int) {
        viewModelScope.launch {
            val playlist = getFirstLandedPlaylistUseCase(audioMediaId).getOrNull()
            if (playlist == null) {
                eventChannel.send(AudioAddEvent.ShowToast("곡이 담긴 재생목록을 찾지 못했습니다."))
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

private fun AudioMedia.toRecentUiState(time: LocalDateTime?, today: LocalDate) = RecentAudioMediaUiState(
    id = id,
    name = name,
    imageFileFullPath = displayImageFileFullPath,
    description = listOfNotNull(
        artist.ifBlank { null },
        time?.let { relativeDateLabel(it.date, today) },
    ).joinToString(" · "),
)
