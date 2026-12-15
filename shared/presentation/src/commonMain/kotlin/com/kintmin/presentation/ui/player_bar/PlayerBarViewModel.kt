package com.kintmin.presentation.ui.player_bar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.MediaControlData
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlin.time.toDuration

class PlayerBarViewModel constructor(
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildUiState(playbackController.playingMediaItem))

    val uiState: StateFlow<PlayerBarUiState> = _uiState.asStateFlow()

    private val intents = Channel<PlayerBarIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PlayerBarIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: PlayerBarIntent) {
        when (intent) {
            PlayerBarIntent.OnClickPlayOrPauseButton -> {
                if (playbackController.isPlaying) {
                    playbackController.pause()
                } else {
                    playbackController.resume()
                }
                _uiState.update {
                    it.copy(isPlaying = playbackController.isPlaying)
                }
            }

            PlayerBarIntent.OnRefreshMediaData -> {
                val currentDuration = playbackController.currentPosition?.toDuration(DurationUnit.MILLISECONDS)

                val playingMediaItem = playbackController.playingMediaItem
                val isSameMedia = uiState.value.id == (playingMediaItem?.mediaId ?: "") &&
                    uiState.value.playbackDuration == (playingMediaItem?.mediaDurationMs ?: 0L).milliseconds &&
                    uiState.value.playlistId == currentPlaylistIdOf(playingMediaItem) &&
                    uiState.value.title == (playingMediaItem?.mediaTitle ?: "") &&
                    uiState.value.imageFileFullPath == playingMediaItem?.mediaArtworkFileUri
                val isChangePlaying = playbackController.isPlaying != uiState.value.isPlaying || currentDuration == null
                if (!isSameMedia) {
                    _uiState.update { buildUiState(playingMediaItem) }
                } else if (isChangePlaying) {
                    _uiState.update {
                        it.copy(isPlaying = playbackController.isPlaying)
                    }
                } else {
                    _uiState.update {
                        it.copy(currentDuration = currentDuration)
                    }
                }
            }
        }
    }

    private fun buildUiState(item: MediaControlData?) = PlayerBarUiState(
        id = item?.mediaId ?: "",
        playlistId = currentPlaylistIdOf(item),
        title = item?.mediaTitle ?: "",
        currentDuration = (playbackController.currentPosition ?: 0).milliseconds,
        playbackDuration = (item?.mediaDurationMs ?: 0L).milliseconds,
        imageFileFullPath = item?.mediaArtworkFileUri,
        isPlaying = playbackController.isPlaying,
    )

    // 큐의 곡을 모두 지워도 포트는 플레이리스트를 쥐고 있다. 걸린 곡이 없으면 듣는 플레이리스트도 없다.
    private fun currentPlaylistIdOf(item: MediaControlData?) = playbackController.currentPlaylistId.takeIf { item != null }
}
