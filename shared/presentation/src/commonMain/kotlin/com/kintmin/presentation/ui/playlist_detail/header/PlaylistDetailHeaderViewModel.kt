package com.kintmin.presentation.ui.playlist_detail.header

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaListFlowUseCase
import com.kintmin.domain.playback.usecase.FetchIsPlaybackRepeatingFlowUseCase
import com.kintmin.domain.playback.usecase.FetchIsPlaybackShufflingFlowUseCase
import com.kintmin.domain.playback.usecase.UpdateIsPlaybackShufflingUseCase
import com.kintmin.domain.playback.usecase.UpdatePlaybackRepeatingUseCase
import com.kintmin.domain.playlist.usecase.FetchPlaylistFlowUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.presentation.extension.toHourMinuteText
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.toMediaControlData
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeEntry
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeEntryResult
import com.kintmin.presentation.ui.playlist_detail.navigation.PlaylistDetailScreenRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistDetailHeaderViewModel constructor(
    savedStateHandle: SavedStateHandle,
    private val playbackController: PlaybackController,
    fetchPlaylistFlowUseCase: FetchPlaylistFlowUseCase,
    fetchIsPlaybackRepeatingFlowUseCase: FetchIsPlaybackRepeatingFlowUseCase,
    fetchIsPlaybackShufflingFlowUseCase: FetchIsPlaybackShufflingFlowUseCase,
    private val updatePlaybackRepeatingUseCase: UpdatePlaybackRepeatingUseCase,
    private val updateIsPlaybackShufflingUseCase: UpdateIsPlaybackShufflingUseCase,
    private val fetchAudioMediaListFlowUseCase: FetchAudioMediaListFlowUseCase,
    private val listeningModeEntry: ListeningModeEntry,
    private val appLog: AppLog,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<PlaylistDetailScreenRoute>()
    private val playlistId = route.playlistId

    private val eventChannel = Channel<PlaylistDetailHeaderEvent>(Channel.BUFFERED)
    val eventFlow: Flow<PlaylistDetailHeaderEvent> = eventChannel.receiveAsFlow()

    val uiState: StateFlow<PlaylistDetailHeaderUiState> =
        combine(
            fetchPlaylistFlowUseCase(playlistId),
            fetchIsPlaybackRepeatingFlowUseCase(),
            fetchIsPlaybackShufflingFlowUseCase(),
        ) { playlist, isRepeating, isShuffling ->
            PlaylistDetailHeaderUiState(
                id = playlist.id,
                imageFileFullPath = playlist.imageFileFullPath,
                name = playlist.name,
                description = playlist.description,
                trackCountText = "${playlist.audioMediaCount}곡",
                playTimeText = playlist.playTimeDuration.toHourMinuteText(),
                isRepeating = isRepeating,
                isShuffling = isShuffling,
                isBasePlaylist = playlist.isBasePlaylist,
                canRemoveTrack = !playlist.type.isAutoManaged,
                isSecretPlaylist = playlist.type.isSecret,
                hasTracks = playlist.audioMediaCount > 0,
                type = playlist.type,
            )
        }.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), PlaylistDetailHeaderUiState(
                id = 0,
                imageFileFullPath = null,
                name = "",
                description = "",
                trackCountText = "",
                playTimeText = "",
                isRepeating = false,
                isShuffling = false,
                isBasePlaylist = route.isBasePlaylist,
            )
        )

    private val intents = Channel<PlaylistDetailHeaderIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PlaylistDetailHeaderIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: PlaylistDetailHeaderIntent) {
        when (intent) {
            PlaylistDetailHeaderIntent.OnClickAdd -> triggerEvent(PlaylistDetailHeaderEvent.NavigateToAddAudioMediaScreen)
            PlaylistDetailHeaderIntent.OnClickEdit -> triggerEvent(PlaylistDetailHeaderEvent.NavigateToEditPlaylistScreen)
            PlaylistDetailHeaderIntent.OnClickPlay -> playbackPlaylist()
            PlaylistDetailHeaderIntent.OnClickRepeat -> updatePlaybackRepeating()
            PlaylistDetailHeaderIntent.OnClickShuffle -> updateIsPlaybackShuffling()
            PlaylistDetailHeaderIntent.OnClickListeningMode -> enterListeningMode(confirmed = false)
            PlaylistDetailHeaderIntent.OnConfirmListeningMode -> enterListeningMode(confirmed = true)
        }
    }

    private fun playbackPlaylist() {
        viewModelScope.launch {
            val mediaControlDataList = fetchAudioMediaListFlowUseCase(playlistId).first().map { it.audioMedia.toMediaControlData() }
            playbackController.playFromPlaylist(playlistId, null, mediaControlDataList)
                .onFailure { appLog.sendErrorLog(ErrorLog("PlaylistDetailHeader", "재생 시작 실패: playlistId=$playlistId", it)) }
        }
    }

    private fun enterListeningMode(confirmed: Boolean) {
        viewModelScope.launch {
            val event = when (listeningModeEntry.enter(playlistId, confirmed)) {
                ListeningModeEntryResult.ENTER -> PlaylistDetailHeaderEvent.NavigateToListeningModeScreen
                ListeningModeEntryResult.ASK -> PlaylistDetailHeaderEvent.ConfirmListeningMode
                ListeningModeEntryResult.FAILED -> PlaylistDetailHeaderEvent.ShowToast(ListeningModeEntry.PLAY_FAILED_MESSAGE)
            }
            eventChannel.send(event)
        }
    }

    private fun updatePlaybackRepeating() {
        viewModelScope.launch {
            val newValue = !uiState.value.isRepeating
            updatePlaybackRepeatingUseCase(newValue)
        }
    }

    private fun updateIsPlaybackShuffling() {
        viewModelScope.launch {
            val newValue = !uiState.value.isShuffling
            updateIsPlaybackShufflingUseCase(newValue)
        }
    }

    private fun triggerEvent(newEvent: PlaylistDetailHeaderEvent) {
        viewModelScope.launch {
            eventChannel.send(newEvent)
        }
    }
}
