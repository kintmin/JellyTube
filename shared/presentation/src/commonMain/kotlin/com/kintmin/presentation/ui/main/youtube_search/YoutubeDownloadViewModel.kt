package com.kintmin.presentation.ui.main.youtube_search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlace
import com.kintmin.domain.audio_media.usecase.FindOwnedAudioMediaPlaceUseCase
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
    private val findOwnedAudioMediaPlaceUseCase: FindOwnedAudioMediaPlaceUseCase,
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
        }
    }

    /** 이미 있는 곡은 받기로 넘기지 않고 이 화면에서 알린다. 넘기면 결과가 잠금화면에도 뜨는 알림으로 간다. */
    private fun startDownload(youtubeUrl: String, playlistId: Int) {
        if (_clickedUrlSet.contains(youtubeUrl)) {
            viewModelScope.launch {
                eventChannel.send(YoutubeDownloadEvent.ShowToast("저장중이거나 저장완료된 영상입니다."))
            }
            return
        }

        _clickedUrlSet.add(youtubeUrl)
        viewModelScope.launch {
            val found = findOwnedAudioMediaPlaceUseCase(youtubeUrl, playlistId)
            val place = found.getOrNull()
            if (found.isSuccess && place == null) {
                executeYoutubeDownload(youtubeUrl, playlistId)
                notificationNotice.onResultWorkStarted()
                return@launch
            }
            // 다시 누르면 받는 중이라는 말 대신 같은 자리를 다시 알린다.
            _clickedUrlSet.remove(youtubeUrl)
            // 확인하지 못한 채 넘기면 이미 있던 곡은 받기가 조용히 끝나 아무것도 알리지 못한다.
            val message = place?.toMessage() ?: "이미 받은 곡인지 확인하지 못했습니다. 다시 눌러 주세요."
            eventChannel.send(YoutubeDownloadEvent.ShowToast(message))
        }
    }

    private fun OwnedAudioMediaPlace.toMessage(): String = when (this) {
        OwnedAudioMediaPlace.Secret -> "이미 비밀 플레이리스트에 있는 곡입니다."
        is OwnedAudioMediaPlace.Playlists -> when (names.size) {
            0 -> "이미 저장된 곡입니다."
            1 -> "이미 '${names[0]}' 에 있는 곡입니다."
            else -> "이미 '${names[0]}' 등 ${names.size}곳에 있는 곡입니다."
        }
    }
}
