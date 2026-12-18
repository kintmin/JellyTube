package com.kintmin.presentation.ui.main.youtube_search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlacement
import com.kintmin.domain.audio_media.usecase.PlaceOwnedAudioMediaOnDownloadUseCase
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.background_work.StartYoutubeDownload
import com.kintmin.presentation.ui.main.navigation.MainScreenRoute
import com.kintmin.presentation.ui.main.navigation.mainScreenTypeMap
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class YoutubeDownloadViewModel constructor(
    savedStateHandle: SavedStateHandle,
    private val executeYoutubeDownload: StartYoutubeDownload,
    private val placeOwnedAudioMediaOnDownloadUseCase: PlaceOwnedAudioMediaOnDownloadUseCase,
    private val notificationNotice: NotificationNotice,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        YoutubeDownloadUiState(
            currentUrl = savedStateHandle.toRoute<MainScreenRoute>(mainScreenTypeMap).searchUrl ?: "https://m.youtube.com/"
        )
    )
    val uiState: StateFlow<YoutubeDownloadUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<YoutubeDownloadEvent>(Channel.BUFFERED)
    val eventFlow = eventChannel.receiveAsFlow()

    private val _clickedUrlSet = mutableSetOf<String>()

    private val intents = Channel<YoutubeDownloadIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: YoutubeDownloadIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: YoutubeDownloadIntent) {
        when(intent) {
            is YoutubeDownloadIntent.OnClickDownload -> startDownload(intent.url, intent.playlistId)
            is YoutubeDownloadIntent.OnChangeUrl -> _uiState.update { it.copy(currentUrl = intent.url) }
            is YoutubeDownloadIntent.OnShowToast -> viewModelScope.launch {
                eventChannel.send(YoutubeDownloadEvent.ShowToast(intent.message))
            }
            YoutubeDownloadIntent.OnClickYoutubeHome -> viewModelScope.launch {
                eventChannel.send(YoutubeDownloadEvent.LoadYoutubeHome)
            }
            YoutubeDownloadIntent.OnConfirmSecretRelease -> releaseFromSecret()
            YoutubeDownloadIntent.OnDismissSecretRelease -> _uiState.update { it.copy(pendingSecretRelease = null) }
        }
    }

    /** 이미 있는 곡은 받기로 넘기지 않고 이 화면에서 담는다. 넘기면 결과가 잠금화면에도 뜨는 알림으로 간다. */
    private fun startDownload(youtubeUrl: String, playlistId: Int) {
        if (_clickedUrlSet.contains(youtubeUrl)) {
            viewModelScope.launch {
                eventChannel.send(YoutubeDownloadEvent.ShowToast("저장중이거나 저장완료된 영상입니다."))
            }
            return
        }

        _clickedUrlSet.add(youtubeUrl)
        viewModelScope.launch {
            val placed = placeOwnedAudioMediaOnDownloadUseCase(youtubeUrl, playlistId)
            if (placed.isSuccess && placed.getOrNull() == null) {
                executeYoutubeDownload(youtubeUrl, playlistId)
                notificationNotice.onResultWorkStarted()
                return@launch
            }
            // 다시 누르면 받는 중이라는 말 대신 지금 놓인 자리를 다시 알린다.
            _clickedUrlSet.remove(youtubeUrl)
            show(placed, youtubeUrl, playlistId)
        }
    }

    private fun releaseFromSecret() {
        val pending = _uiState.value.pendingSecretRelease ?: return
        _uiState.update { it.copy(pendingSecretRelease = null) }
        viewModelScope.launch {
            show(placeOwnedAudioMediaOnDownloadUseCase(pending.url, pending.playlistId, releaseFromSecret = true), pending.url, pending.playlistId)
        }
    }

    private suspend fun show(placed: Result<OwnedAudioMediaPlacement?>, url: String, playlistId: Int) {
        // 확인하지 못한 채 받기로 넘기면 이미 있던 곡은 받기가 조용히 끝나 아무것도 알리지 못한다.
        val placement = placed.getOrNull() ?: return eventChannel.send(YoutubeDownloadEvent.ShowToast("받지 못했습니다. 다시 눌러 주세요."))
        if (placement is OwnedAudioMediaPlacement.NeedsSecretRelease) {
            _uiState.update {
                it.copy(
                    pendingSecretRelease = PendingSecretRelease(
                        url = url,
                        playlistId = playlistId,
                        audioMediaName = placement.audioMediaName,
                        secretPlaylistNames = placement.secretPlaylistNames,
                        targetPlaylistName = placement.targetPlaylistName,
                    ),
                )
            }
            return
        }
        eventChannel.send(YoutubeDownloadEvent.ShowToast(placement.toMessage()))
    }

    private fun OwnedAudioMediaPlacement.toMessage(): String = when (this) {
        is OwnedAudioMediaPlacement.Added -> when {
            isReleasedFromSecret -> "비밀 플레이리스트에서 빼 '$playlistName' 에 담았습니다."
            isUnlinkedFromOpenPlaylists -> "'$playlistName' 에 담았습니다. 다른 플레이리스트에서는 빠졌습니다."
            else -> "'$playlistName' 에 담았습니다."
        }
        is OwnedAudioMediaPlacement.AlreadyInTarget -> "이미 '$playlistName' 에 있는 곡입니다."
        is OwnedAudioMediaPlacement.AlreadyClassified ->
            playlistNames.toPlaceText()?.let { "이미 $it 에 있는 곡이라 미분류에 담지 않았습니다." } ?: "이미 저장된 곡입니다."
        // 비밀모드가 꺼져 있으면 비밀에 있다는 것도 화면에 내지 않는다. 까닭은 앱 로그에만 남긴다.
        OwnedAudioMediaPlacement.SecretLocked -> "받지 못했습니다. 앱 로그에서 원인을 확인할 수 있습니다."
        is OwnedAudioMediaPlacement.NeedsSecretRelease -> error("확인을 거쳐야 하는 결과다")
    }
}

/** 이름이 사용자 입력이라 조사를 붙이지 않는다. 비었으면 null 이다. */
internal fun List<String>.toPlaceText(): String? = when (size) {
    0 -> null
    1 -> "'${first()}'"
    else -> "'${first()}' 등 ${size}곳"
}
