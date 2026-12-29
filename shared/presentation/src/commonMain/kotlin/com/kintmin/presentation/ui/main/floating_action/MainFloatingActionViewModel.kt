package com.kintmin.presentation.ui.main.floating_action

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.audio_track.usecase.UpdatePlaylistIdOnDownloadUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.domain.youtube.model.YoutubeUrlKind
import com.kintmin.domain.youtube.rule.YoutubeUrl
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainFloatingActionViewModel constructor(
    fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
    fetchSecretModeEnabledFlowUseCase: FetchSecretModeEnabledFlowUseCase,
    private val updatePlaylistIdOnDownloadUseCase: UpdatePlaylistIdOnDownloadUseCase,
    private val addNewPlaylistUseCase: AddNewPlaylistUseCase,
) : ViewModel() {

    private val isPlaylistBottomSheetVisible = MutableStateFlow(false)
    private val pendingDownloadChoice = MutableStateFlow<PendingDownloadChoice?>(null)

    /** "이 곡만" 을 고른 재생목록. 그 재생목록을 떠나기 전까지는 다시 묻지 않는다. */
    private var singleOnlyPlaylistId: String? = null

    private val eventChannel = Channel<MainFloatingActionEvent>(Channel.BUFFERED)
    val eventFlow = eventChannel.receiveAsFlow()

    val uiState: StateFlow<MainFloatingActionUiState> = combine(
        fetchDownloadTargetPlaylistsFlowUseCase(),
        isPlaylistBottomSheetVisible,
        pendingDownloadChoice,
        fetchSecretModeEnabledFlowUseCase(),
    ) { downloadTarget, isBottomSheetVisible, pendingChoice, isSecretModeEnabled ->
        val selectablePlaylistList = downloadTarget.selectable.map { playlist ->
            DownloadPlaylistUiState(
                id = playlist.id,
                name = if (playlist.type == PlaylistType.UNCATEGORIZED) PlaylistType.UNCATEGORIZED.defaultName else playlist.name,
                isSelected = playlist.id == downloadTarget.targetId,
                isSecret = playlist.type.isSecret,
                isUncategorized = playlist.type == PlaylistType.UNCATEGORIZED,
            )
        }

        MainFloatingActionUiState(
            playlistIdOnDownload = downloadTarget.targetId,
            playlistIdOnDownloadName = selectablePlaylistList.firstOrNull { it.isSelected }?.name
                ?: if (downloadTarget.targetId == null) "불러오는 중" else PlaylistType.UNCATEGORIZED.defaultName,
            isDownloadTargetReady = downloadTarget.targetId != null,
            selectablePlaylistList = selectablePlaylistList,
            isPlaylistBottomSheetVisible = isBottomSheetVisible,
            isSecretModeEnabled = isSecretModeEnabled,
            downloadChoiceUrl = pendingChoice?.url,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MainFloatingActionUiState(),
    )

    private val intents = Channel<MainFloatingActionIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: MainFloatingActionIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: MainFloatingActionIntent) {
        when (intent) {
            is MainFloatingActionIntent.OnClickDownload -> {
                handleClickDownload(intent.url, intent.playlistId)
            }
            MainFloatingActionIntent.OnClickPlaylistButton -> {
                isPlaylistBottomSheetVisible.value = true
            }
            MainFloatingActionIntent.OnDismissPlaylistBottomSheet -> {
                isPlaylistBottomSheetVisible.value = false
            }
            is MainFloatingActionIntent.OnSelectPlaylist -> {
                updatePlaylistIdOnDownload(intent.playlistId)
            }
            is MainFloatingActionIntent.OnCreatePlaylist -> createPlaylistAsDownloadTarget(intent.title, intent.type)
            MainFloatingActionIntent.OnChooseSingleDownload -> {
                pendingDownloadChoice.value?.let {
                    singleOnlyPlaylistId = YoutubeUrl.playlistIdOf(it.url)
                    send(MainFloatingActionEvent.Download(it.url, it.playlistId))
                }
                pendingDownloadChoice.value = null
            }
            MainFloatingActionIntent.OnChoosePlaylistDownload -> {
                pendingDownloadChoice.value?.let { send(MainFloatingActionEvent.NavigateToPlaylistDownload(it.url)) }
                pendingDownloadChoice.value = null
            }
            MainFloatingActionIntent.OnDismissDownloadChoice -> {
                pendingDownloadChoice.value = null
            }
            is MainFloatingActionIntent.OnChangeUrl -> {
                if (YoutubeUrl.playlistIdOf(intent.url) != singleOnlyPlaylistId) singleOnlyPlaylistId = null
            }
        }
    }

    private fun updatePlaylistIdOnDownload(playlistId: Int) {
        viewModelScope.launch {
            updatePlaylistIdOnDownloadUseCase(playlistId)
            isPlaylistBottomSheetVisible.value = false
        }
    }

    private fun createPlaylistAsDownloadTarget(title: String, type: PlaylistType) {
        viewModelScope.launch {
            addNewPlaylistUseCase(title, type)
                .onSuccess { playlistId -> updatePlaylistIdOnDownload(playlistId) }
                .onFailure {
                    isPlaylistBottomSheetVisible.value = false
                    eventChannel.send(
                        MainFloatingActionEvent.ShowToast("플레이리스트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                    )
                }
        }
    }

    private fun handleClickDownload(url: String, playlistId: Int) {
        when (YoutubeUrl.kindOf(url)) {
            YoutubeUrlKind.VIDEO -> send(MainFloatingActionEvent.Download(url, playlistId))
            YoutubeUrlKind.PLAYLIST -> send(MainFloatingActionEvent.NavigateToPlaylistDownload(url))
            YoutubeUrlKind.VIDEO_IN_PLAYLIST ->
                if (YoutubeUrl.playlistIdOf(url) == singleOnlyPlaylistId) {
                    send(MainFloatingActionEvent.Download(url, playlistId))
                } else {
                    pendingDownloadChoice.value = PendingDownloadChoice(url, playlistId)
                }
            YoutubeUrlKind.NOT_DOWNLOADABLE -> send(MainFloatingActionEvent.ShowToast("다운받을 영상이나 재생목록을 골라주세요."))
        }
    }

    private fun send(event: MainFloatingActionEvent) {
        viewModelScope.launch { eventChannel.send(event) }
    }

    private data class PendingDownloadChoice(val url: String, val playlistId: Int)
}

