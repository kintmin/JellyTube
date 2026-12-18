package com.kintmin.presentation.ui.main.youtube_search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlacement
import com.kintmin.domain.audio_media.usecase.IsAudioMediaDownloadingUseCase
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
    private val isAudioMediaDownloadingUseCase: IsAudioMediaDownloadingUseCase,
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
            YoutubeDownloadIntent.OnConfirmSecretChange -> confirmSecretChange()
            YoutubeDownloadIntent.OnDismissSecretChange -> _uiState.update { it.copy(pendingSecretChange = null) }
        }
    }

    /** 이미 있는 곡은 받기로 넘기지 않고 이 화면에서 담는다. 넘기면 결과가 잠금화면에도 뜨는 알림으로 간다. */
    private fun startDownload(youtubeUrl: String, playlistId: Int) {
        viewModelScope.launch {
            // 받는 중인지는 곡이 없을 때만 본다 — 받기가 끝난 곡은 받을 곳을 바꿔 다시 누르면 거기 담아야 한다.
            val placed = placeOwnedAudioMediaOnDownloadUseCase(youtubeUrl, playlistId)
            if (placed.isSuccess && placed.getOrNull() == null) {
                if (isAudioMediaDownloadingUseCase(youtubeUrl)) {
                    return@launch eventChannel.send(YoutubeDownloadEvent.ShowToast("저장중인 영상입니다."))
                }
                executeYoutubeDownload(youtubeUrl, playlistId)
                notificationNotice.onResultWorkStarted()
                return@launch
            }
            show(placed, youtubeUrl, playlistId)
        }
    }

    private fun confirmSecretChange() {
        val pending = _uiState.value.pendingSecretChange ?: return
        _uiState.update { it.copy(pendingSecretChange = null) }
        viewModelScope.launch {
            show(placeOwnedAudioMediaOnDownloadUseCase(pending.url, pending.playlistId, confirmed = true), pending.url, pending.playlistId)
        }
    }

    private suspend fun show(placed: Result<OwnedAudioMediaPlacement?>, url: String, playlistId: Int) {
        // 확인하지 못한 채 받기로 넘기면 이미 있던 곡은 받기가 조용히 끝나 아무것도 알리지 못한다.
        val placement = placed.getOrNull() ?: return eventChannel.send(YoutubeDownloadEvent.ShowToast("받지 못했습니다. 다시 눌러 주세요."))
        val pending = when (placement) {
            is OwnedAudioMediaPlacement.NeedsSecretRelease -> PendingSecretChange.Release(
                url = url,
                playlistId = playlistId,
                audioMediaName = placement.audioMediaName,
                secretPlaylistNames = placement.secretPlaylistNames,
                targetPlaylistName = placement.targetPlaylistName,
            )
            is OwnedAudioMediaPlacement.NeedsSecretMove -> PendingSecretChange.Move(
                url = url,
                playlistId = playlistId,
                audioMediaName = placement.audioMediaName,
                targetPlaylistName = placement.targetPlaylistName,
            )
            else -> return eventChannel.send(YoutubeDownloadEvent.ShowToast(placement.toMessage()))
        }
        _uiState.update { it.copy(pendingSecretChange = pending) }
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
        is OwnedAudioMediaPlacement.NeedsSecretRelease,
        is OwnedAudioMediaPlacement.NeedsSecretMove -> error("확인을 거쳐야 하는 결과다")
    }
}

/** 이름이 사용자 입력이라 조사를 붙이지 않는다. 비었으면 null 이다. */
internal fun List<String>.toPlaceText(): String? = when (size) {
    0 -> null
    1 -> "'${first()}'"
    else -> "'${first()}' 등 ${size}곳"
}
