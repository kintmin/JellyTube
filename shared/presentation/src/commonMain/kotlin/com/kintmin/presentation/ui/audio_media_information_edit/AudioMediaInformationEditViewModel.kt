package com.kintmin.presentation.ui.audio_media_information_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.usecase.ResetAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaUseCase
import com.kintmin.domain.audio_track.usecase.AddAudioMediaListToPlaylistUseCase
import com.kintmin.domain.audio_track.usecase.DeleteAudioTrackListUseCase
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.playlist.usecase.FetchAllPlaylistFlowUseCase
import com.kintmin.domain.secret_mode.addableTargetsFor
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.usecase.ObserveHasThumbnailEditUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.model.toMediaControlData
import com.kintmin.presentation.ui.audio_media_detail.navigation.AudioMediaDetailScreenRoute
import com.kintmin.presentation.util.Debounce
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AudioMediaInformationEditViewModel constructor(
    savedStateHandle: SavedStateHandle,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    fetchAllPlaylistFlowUseCase: FetchAllPlaylistFlowUseCase,
    observeHasThumbnailEditUseCase: ObserveHasThumbnailEditUseCase,
    private val updateAudioMediaUseCase: UpdateAudioMediaUseCase,
    private val deleteAudioTrackListUseCase: DeleteAudioTrackListUseCase,
    private val addAudioMediaListToPlaylistUseCase: AddAudioMediaListToPlaylistUseCase,
    private val updateAudioMediaImageUseCase: UpdateAudioMediaImageUseCase,
    private val resetAudioMediaImageUseCase: ResetAudioMediaImageUseCase,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val audioMediaId = savedStateHandle.toRoute<AudioMediaDetailScreenRoute>().audioMediaId

    private val _eventChannel = Channel<AudioMediaInformationEditEvent>(Channel.BUFFERED)
    val eventFlow: Flow<AudioMediaInformationEditEvent> = _eventChannel.receiveAsFlow()

    private val nameDebounce = Debounce(200)
    private val artistDebounce = Debounce(200)
    private val descriptionDebounce = Debounce(200)

    private val isAddPlaylistBottomSheetVisible = MutableStateFlow(false)

    val uiState: StateFlow<AudioMediaInformationEditUiState> = combine(
        fetchAudioMediaDetailFlowUseCase(audioMediaId),
        fetchAllPlaylistFlowUseCase(),
        isAddPlaylistBottomSheetVisible,
        observeHasThumbnailEditUseCase(ThumbnailEditTarget.AudioMedia, audioMediaId),
    ) { linked, allPlaylists, isBottomSheetVisible, hasEditedThumbnail ->
        val audioMedia = linked.toAudioMediaInformationEditUiState()
        val linkedPlaylistIds = audioMedia.playlists.map { it.playlistId }.toSet()
        audioMedia.copy(
            selectablePlaylists = allPlaylists
                .addableTargetsFor(linked.map { it.playlist.type })
                .filterNot { playlist -> playlist.isBasePlaylist || playlist.id in linkedPlaylistIds }
                .map { playlist ->
                    AudioMediaInformationEditUiState.Playlist(
                        playlistId = playlist.id,
                        playlistName = playlist.name,
                        isBasePlaylist = playlist.isBasePlaylist,
                    )
                },
            isAddPlaylistBottomSheetVisible = isBottomSheetVisible,
            hasEditedThumbnail = hasEditedThumbnail,
        )
    }
        .stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), AudioMediaInformationEditUiState(
                audioMediaId = audioMediaId,
                imageFileFullPath = null,
                audioMediaName = "",
                artist = "",
                playTime = "",
                audioMediaCreationTime = "",
                source = "",
                audioMediaDescription = "",
                playlists = listOf(),
            )
        )

    private val intents = Channel<AudioMediaInformationEditIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: AudioMediaInformationEditIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: AudioMediaInformationEditIntent) {
        when (intent) {
            is AudioMediaInformationEditIntent.OnAudioMediaArtistChanged -> updateAudioArtist(artist = intent.text)
            is AudioMediaInformationEditIntent.OnAudioMediaDescriptionChanged -> updateAudioDescription(description = intent.text)
            is AudioMediaInformationEditIntent.OnAudioMediaNameChanged -> updateAudioMediaName(name = intent.text)
            is AudioMediaInformationEditIntent.OnClickDeleteLinkedPlaylist -> deleteLinkedPlaylist(intent.playlistId)
            AudioMediaInformationEditIntent.OnClickShowAddPlaylistBottomSheet -> isAddPlaylistBottomSheetVisible.value = true
            AudioMediaInformationEditIntent.OnDismissAddPlaylistBottomSheet -> isAddPlaylistBottomSheetVisible.value = false
            is AudioMediaInformationEditIntent.OnClickAddLinkedPlaylist -> addLinkedPlaylist(intent.playlistId)
            is AudioMediaInformationEditIntent.OnPickAudioMediaImage -> updateAudioMediaImage(intent.imageData)
            AudioMediaInformationEditIntent.OnClickResetAudioMediaImage -> resetAudioMediaImage()
        }
    }

    private fun updateAudioMediaImage(imageData: ByteArray) {
        viewModelScope.launch {
            updateAudioMediaImageUseCase(id = audioMediaId, imageData = imageData).onSuccess {
                syncPlaybackQueue()
            }.onFailure {
                _eventChannel.send(
                    AudioMediaInformationEditEvent.ShowToast("사진을 불러오지 못했습니다. 다른 사진을 골라 주세요.")
                )
            }
        }
    }

    private fun resetAudioMediaImage() {
        viewModelScope.launch {
            resetAudioMediaImageUseCase(id = audioMediaId).onSuccess {
                syncPlaybackQueue()
            }.onFailure {
                _eventChannel.send(AudioMediaInformationEditEvent.ShowToast("기본 썸네일로 되돌리지 못했습니다."))
            }
        }
    }

    private fun updateAudioMediaName(name: String) {
        viewModelScope.launch {
            nameDebounce {
                updateAudioMediaUseCase(
                    id = audioMediaId,
                    name = name,
                ).onSuccess { syncPlaybackQueue() }
            }
        }
    }

    private fun updateAudioArtist(artist: String) {
        viewModelScope.launch {
            artistDebounce {
                updateAudioMediaUseCase(
                    id = audioMediaId,
                    artist = artist,
                ).onSuccess { syncPlaybackQueue() }
            }
        }
    }

    private fun updateAudioDescription(description: String) {
        viewModelScope.launch {
            descriptionDebounce {
                updateAudioMediaUseCase(
                    id = audioMediaId,
                    description = description,
                ).onSuccess { syncPlaybackQueue() }
            }
        }
    }

    // 재생 큐는 곡을 걸 때의 정보를 들고 있어 다른 플레이리스트를 걸기 전까지 옛 정보를 보인다.
    private suspend fun syncPlaybackQueue() {
        val audioMedia = fetchAudioMediaDetailFlowUseCase(audioMediaId).first().firstOrNull()?.audioMedia ?: return
        playbackController.tryUpdateMediaInfo(mediaId = audioMedia.id, mediaItem = audioMedia.toMediaControlData())
    }

    private fun deleteLinkedPlaylist(playlistId: Int) {
        viewModelScope.launch {
            deleteAudioTrackListUseCase(playlistId, listOf(audioMediaId))
        }
    }

    private fun addLinkedPlaylist(playlistId: Int) {
        viewModelScope.launch {
            addAudioMediaListToPlaylistUseCase(playlistId, listOf(audioMediaId))
            isAddPlaylistBottomSheetVisible.value = false
        }
    }
}
