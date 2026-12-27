package com.kintmin.presentation.ui.audio_media_detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_edit.usecase.ObserveAudioEditSavingUseCase
import com.kintmin.domain.audio_edit.usecase.RevertAudioEditUseCase
import com.kintmin.domain.audio_media.model.ImageFileInfo
import com.kintmin.domain.audio_media.usecase.DeleteAudioMediaUseCase
import com.kintmin.domain.audio_media.usecase.FetchAudioFileExtUseCase
import com.kintmin.domain.audio_media.usecase.FetchAudioFileSizeUseCase
import com.kintmin.domain.audio_media.usecase.FetchImageFileInfoUseCase
import com.kintmin.domain.audio_media.usecase.MoveAudioMediaToDeviceUseCase
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.karaoke_number.usecase.ApplyKaraokeNumberToAudioMediaUseCase
import com.kintmin.domain.karaoke_number.usecase.DeleteAudioMediaKaraokeNumberUseCase
import com.kintmin.domain.listen_history.usecase.GetAudioMediaListeningUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectIdByAudioMediaIdFlowUseCase
import com.kintmin.presentation.extension.aspectRatio
import com.kintmin.presentation.extension.displayName
import com.kintmin.presentation.extension.resolutionText
import com.kintmin.presentation.extension.toFileSizeText
import com.kintmin.presentation.extension.toListenedText
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.playback.toMediaControlData
import com.kintmin.presentation.ui.audio_media_detail.navigation.AudioMediaDetailScreenRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AudioMediaDetailViewModel constructor(
    savedStateHandle: SavedStateHandle,
    fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    observeAudioEditSavingUseCase: ObserveAudioEditSavingUseCase,
    getAudioMediaListeningUseCase: GetAudioMediaListeningUseCase,
    fetchMelodyProjectIdByAudioMediaIdFlowUseCase: FetchMelodyProjectIdByAudioMediaIdFlowUseCase,
    private val fetchAudioFileSizeUseCase: FetchAudioFileSizeUseCase,
    private val fetchAudioFileExtUseCase: FetchAudioFileExtUseCase,
    private val moveAudioMediaToDeviceUseCase: MoveAudioMediaToDeviceUseCase,
    private val fetchImageFileInfoUseCase: FetchImageFileInfoUseCase,
    private val deleteAudioMediaUseCase: DeleteAudioMediaUseCase,
    private val deleteAudioMediaKaraokeNumberUseCase: DeleteAudioMediaKaraokeNumberUseCase,
    private val applyKaraokeNumberToAudioMediaUseCase: ApplyKaraokeNumberToAudioMediaUseCase,
    private val revertAudioEditUseCase: RevertAudioEditUseCase,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val audioMediaId = savedStateHandle.toRoute<AudioMediaDetailScreenRoute>().audioMediaId

    private val eventChannel = Channel<AudioMediaDetailEvent>(Channel.BUFFERED)
    val eventFlow: Flow<AudioMediaDetailEvent> = eventChannel.receiveAsFlow()

    private val isDeleting = MutableStateFlow(false)
    private val isMovingToDevice = MutableStateFlow(false)

    // 용량을 읽는 쪽이 같은 흐름을 또 구독하면 DB 쿼리가 두 벌 돈다.
    // null 은 아직 DB 에서 읽지 않았다는 뜻이다 — 빈 목록은 "삭제된 음원" 이라 초기값으로 쓸 수 없다.
    private val detailFlow: StateFlow<List<PlaylistTrackAggregate>?> =
        fetchAudioMediaDetailFlowUseCase(audioMediaId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // 파일을 읽는 동안 화면이 멈추지 않도록 먼저 빈 값을 내고, 가리키는 파일이 바뀔 때만 다시 읽는다.
    // 기기 원본은 주소에 확장자가 없어 형식도 여기서 읽는다.
    private val audioFileInfo: Flow<Pair<String?, String>> = detailFlow
        .map { it?.firstOrNull()?.audioMedia?.playbackLocation }
        .distinctUntilChanged()
        .map { path ->
            if (path == null) return@map null to ""
            fetchAudioFileExtUseCase(path).getOrNull() to
                (fetchAudioFileSizeUseCase(path).getOrNull()?.toFileSizeText() ?: "알 수 없음")
        }
        .onStart { emit(null to "") }

    // 경로와 짝으로 내보낸다. 새 그림의 크기를 읽기 전에 옛 비율로 그리면 칸이 튄다.
    private val imageFileInfo: Flow<Pair<String?, ImageFileInfo?>> = detailFlow
        .map { it?.firstOrNull()?.audioMedia?.displayImageFileFullPath }
        .distinctUntilChanged()
        .map { path -> path to path?.let { fetchImageFileInfoUseCase(it).getOrNull() } }

    val uiState: StateFlow<AudioMediaDetailUiState> = combine(
        detailFlow.filterNotNull(),
        combine(
            observeAudioEditSavingUseCase(audioMediaId),
            getAudioMediaListeningUseCase(audioMediaId),
            fetchMelodyProjectIdByAudioMediaIdFlowUseCase().map { it[audioMediaId] },
            ::Triple,
        ),
        combine(isDeleting, isMovingToDevice, ::Pair),
        audioFileInfo,
        imageFileInfo,
    ) { detail, (isAudioEditSaving, listening, melodyProjectId), (isDeleting, isMovingToDevice), (audioFileExt, audioFileSizeText), (imagePath, imageInfo) ->
        val state = detail.toAudioMediaDetailUiState()
        if (state.imageFileFullPath != imagePath) return@combine null
        state.copy(
            imageAspectRatio = imageInfo?.aspectRatio,
            imageFileFormat = imageInfo?.format?.displayName.orEmpty(),
            imageResolution = imageInfo?.resolutionText.orEmpty(),
            audioFileFormat = audioFileExt?.ifEmpty { null } ?: state.audioFileFormat,
            audioFileSizeText = audioFileSizeText,
            canMoveToDevice = state.canMoveToDevice && !isMovingToDevice,
            isMovingToDevice = isMovingToDevice,
            isAudioEditSaving = isAudioEditSaving,
            melodyProjectId = melodyProjectId,
            playCount = listening.playCount,
            listenedText = listening.listened.toListenedText(),
            isDeleting = isDeleting,
        )
    }
        .filterNotNull()
        .stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), AudioMediaDetailUiState(
                audioMediaId = audioMediaId,
                imageFileFullPath = null,
                audioMediaName = "",
                artist = "",
                playTime = "",
                playbackDurationSeconds = null,
                audioDurationSeconds = null,
                audioMediaCreationTime = "",
                audioFileFormat = "",
                audioFileSizeText = "",
                source = "",
                webViewUrl = null,
                audioMediaDescription = "",
                hasLyrics = false,
                tjKaraokeNumber = null,
                hasEditedAudio = false,
                playlists = listOf(),
                isLoaded = false,
            )
        )

    private val intents = Channel<AudioMediaDetailIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: AudioMediaDetailIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: AudioMediaDetailIntent) {
        when (intent) {
            AudioMediaDetailIntent.OnClickDeleteAudioMedia -> deleteAudioMedia()
            AudioMediaDetailIntent.OnClickUnlinkKaraokeNumber -> unlinkKaraokeNumber()
            is AudioMediaDetailIntent.OnSubmitKaraokeNumber -> linkKaraokeNumber(intent.number)
            AudioMediaDetailIntent.OnClickRevertAudioEdit -> revertAudioEdit()
            AudioMediaDetailIntent.OnClickMoveToDevice -> moveToDevice()
            AudioMediaDetailIntent.OnClickShare -> shareAudioFile()
        }
    }

    private fun shareAudioFile() {
        val audioMedia = detailFlow.value?.firstOrNull()?.audioMedia ?: return
        triggerEvent(
            AudioMediaDetailEvent.ShareAudioFile(
                fileFullPath = audioMedia.playbackLocation,
                title = audioMedia.name,
                artist = audioMedia.artist,
            )
        )
    }

    private fun moveToDevice() {
        val audioMedia = detailFlow.value?.firstOrNull()?.audioMedia ?: return
        if (isMovingToDevice.value) return

        isMovingToDevice.value = true
        viewModelScope.launch {
            moveAudioMediaToDeviceUseCase(audioMedia)
                .onSuccess { moved ->
                    // 큐가 지운 앱 파일을 가리키고 있다.
                    playbackController.tryReplaceMediaItem(mediaId = moved.id, mediaItem = moved.toMediaControlData())
                    eventChannel.send(AudioMediaDetailEvent.ShowToast("기기 음악 폴더로 옮겼습니다."))
                }
                .onFailure { throwable ->
                    eventChannel.send(AudioMediaDetailEvent.ShowToast(throwable.message ?: "기기로 옮기지 못했습니다."))
                }
            isMovingToDevice.value = false
        }
    }

    private fun deleteAudioMedia() {
        if (isDeleting.value) return

        isDeleting.value = true
        viewModelScope.launch {
            deleteAudioMediaUseCase(audioMediaId, uiState.value.source)
                .onSuccess { triggerEvent(AudioMediaDetailEvent.OnNavigateToBack) }
                .onFailure { throwable ->
                    // 실패했으면 화면에 남아야 한다. 떠나면 지워졌는지 아닌지 알 수 없다.
                    isDeleting.value = false
                    eventChannel.send(
                        AudioMediaDetailEvent.ShowToast(throwable.message ?: "음원을 삭제하지 못했습니다.")
                    )
                }
        }
    }

    private fun linkKaraokeNumber(number: String) {
        viewModelScope.launch {
            applyKaraokeNumberToAudioMediaUseCase(audioMediaId, number)
        }
    }

    private fun unlinkKaraokeNumber() {
        viewModelScope.launch {
            deleteAudioMediaKaraokeNumberUseCase(audioMediaId)
        }
    }

    private fun revertAudioEdit() {
        if (uiState.value.isAudioEditSaving) return

        viewModelScope.launch {
            revertAudioEditUseCase(audioMediaId).onSuccess { audioMedia ->
                // 재생 큐는 같은 플레이리스트를 다시 재생할 때 갱신되지 않아 직접 교체해야 한다
                playbackController.tryReplaceMediaItem(
                    mediaId = audioMedia.id,
                    mediaItem = audioMedia.toMediaControlData(),
                )
            }.onFailure { throwable ->
                eventChannel.send(AudioMediaDetailEvent.ShowToast(throwable.message ?: "원본으로 되돌리지 못했습니다."))
            }
        }
    }

    private fun triggerEvent(newEvent: AudioMediaDetailEvent) {
        viewModelScope.launch {
            eventChannel.send(newEvent)
        }
    }
}
