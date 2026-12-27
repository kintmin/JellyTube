package com.kintmin.presentation.ui.audio_media_information_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.ImageFileInfo
import com.kintmin.domain.audio_media.usecase.DeleteAudioMediaUseCase
import com.kintmin.domain.audio_media.usecase.FetchImageFileInfoUseCase
import com.kintmin.domain.audio_media.usecase.ResetAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaUseCase
import com.kintmin.domain.audio_track.usecase.AddAudioMediaListToPlaylistUseCase
import com.kintmin.domain.audio_track.usecase.DeleteAudioTrackListUseCase
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectIdByAudioMediaIdFlowUseCase
import com.kintmin.domain.playlist.usecase.FetchAllPlaylistFlowUseCase
import com.kintmin.domain.secret_mode.rule.addableTargetsFor
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.domain.thumbnail_edit.usecase.ObserveHasThumbnailEditUseCase
import com.kintmin.presentation.extension.aspectRatio
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.ui.audio_media_detail.navigation.AudioMediaDetailScreenRoute
import com.kintmin.presentation.util.Debounce
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AudioMediaInformationEditViewModel constructor(
    savedStateHandle: SavedStateHandle,
    fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    fetchAllPlaylistFlowUseCase: FetchAllPlaylistFlowUseCase,
    observeHasThumbnailEditUseCase: ObserveHasThumbnailEditUseCase,
    fetchMelodyProjectIdByAudioMediaIdFlowUseCase: FetchMelodyProjectIdByAudioMediaIdFlowUseCase,
    private val updateAudioMediaUseCase: UpdateAudioMediaUseCase,
    private val deleteAudioTrackListUseCase: DeleteAudioTrackListUseCase,
    private val addAudioMediaListToPlaylistUseCase: AddAudioMediaListToPlaylistUseCase,
    private val updateAudioMediaImageUseCase: UpdateAudioMediaImageUseCase,
    private val resetAudioMediaImageUseCase: ResetAudioMediaImageUseCase,
    private val fetchImageFileInfoUseCase: FetchImageFileInfoUseCase,
    private val deleteAudioMediaUseCase: DeleteAudioMediaUseCase,
) : ViewModel() {

    private val audioMediaId = savedStateHandle.toRoute<AudioMediaDetailScreenRoute>().audioMediaId

    private val _eventChannel = Channel<AudioMediaInformationEditEvent>(Channel.BUFFERED)
    val eventFlow: Flow<AudioMediaInformationEditEvent> = _eventChannel.receiveAsFlow()

    private val nameDebounce = Debounce(200)
    private val artistDebounce = Debounce(200)
    private val descriptionDebounce = Debounce(200)

    private val isAddPlaylistBottomSheetVisible = MutableStateFlow(false)
    private val isDeleting = MutableStateFlow(false)

    // 그림 크기를 읽는 쪽이 같은 흐름을 또 구독하면 DB 쿼리가 두 벌 돈다.
    private val detailFlow = fetchAudioMediaDetailFlowUseCase(audioMediaId)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    // 경로와 짝으로 내보낸다. 새 그림의 크기를 읽기 전에 옛 비율로 그리면 칸이 튄다.
    private val imageFileInfo: Flow<Pair<String?, ImageFileInfo?>> = detailFlow
        .map { it.firstOrNull()?.audioMedia?.displayImageFileFullPath }
        .distinctUntilChanged()
        .map { path -> path to path?.let { fetchImageFileInfoUseCase(it).getOrNull() } }

    val uiState: StateFlow<AudioMediaInformationEditUiState> = combine(
        detailFlow,
        fetchAllPlaylistFlowUseCase(),
        combine(
            isAddPlaylistBottomSheetVisible,
            isDeleting,
            fetchMelodyProjectIdByAudioMediaIdFlowUseCase().map { audioMediaId in it },
            ::Triple,
        ),
        observeHasThumbnailEditUseCase(ThumbnailEditTarget.AudioMedia, audioMediaId),
        imageFileInfo,
    ) { linked, allPlaylists, (isBottomSheetVisible, isDeleting, hasMelodyProject), hasEditedThumbnail, (imagePath, imageInfo) ->
        // 화면을 연 채로 곡이 지워지면 빈 목록이 온다. 마지막 화면을 그대로 둔다.
        if (linked.isEmpty()) return@combine null
        val audioMedia = linked.toAudioMediaInformationEditUiState()
        if (audioMedia.imageFileFullPath != imagePath) return@combine null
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
            imageAspectRatio = imageInfo?.aspectRatio,
            hasMelodyProject = hasMelodyProject,
            isDeleting = isDeleting,
        )
    }
        .filterNotNull()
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
            AudioMediaInformationEditIntent.OnClickDeleteAudioMedia -> deleteAudioMedia()
        }
    }

    private fun deleteAudioMedia() {
        if (isDeleting.value) return

        isDeleting.value = true
        viewModelScope.launch {
            deleteAudioMediaUseCase(audioMediaId, uiState.value.source)
                .onSuccess { _eventChannel.send(AudioMediaInformationEditEvent.OnDeleted) }
                .onFailure { throwable ->
                    // 실패했으면 화면에 남아야 한다. 떠나면 지워졌는지 아닌지 알 수 없다.
                    isDeleting.value = false
                    _eventChannel.send(
                        AudioMediaInformationEditEvent.ShowToast(throwable.message ?: "음원을 삭제하지 못했습니다.")
                    )
                }
        }
    }

    private fun updateAudioMediaImage(imageData: ByteArray) {
        viewModelScope.launch {
            updateAudioMediaImageUseCase(id = audioMediaId, imageData = imageData).onFailure {
                _eventChannel.send(
                    AudioMediaInformationEditEvent.ShowToast("사진을 불러오지 못했습니다. 다른 사진을 골라 주세요.")
                )
            }
        }
    }

    private fun resetAudioMediaImage() {
        viewModelScope.launch {
            resetAudioMediaImageUseCase(id = audioMediaId).onFailure {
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
                )
            }
        }
    }

    private fun updateAudioArtist(artist: String) {
        viewModelScope.launch {
            artistDebounce {
                updateAudioMediaUseCase(
                    id = audioMediaId,
                    artist = artist,
                )
            }
        }
    }

    private fun updateAudioDescription(description: String) {
        viewModelScope.launch {
            descriptionDebounce {
                updateAudioMediaUseCase(
                    id = audioMediaId,
                    description = description,
                )
            }
        }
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
