package com.kintmin.presentation.ui.secret_playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.app_setting.usecase.FetchPlaylistViewModeFlowUseCase
import com.kintmin.domain.app_setting.usecase.UpdatePlaylistViewModeUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.DeletePlaylistUseCase
import com.kintmin.domain.playlist.usecase.DeletePlaylistWithTracksUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.domain.playlist.usecase.FetchPlaylistsByTypeUseCase
import com.kintmin.domain.playlist.usecase.UpdatePlaylistSequenceUseCase
import com.kintmin.domain.secret_mode.model.SecretModeEndReason
import com.kintmin.domain.secret_mode.model.SecretModeStartReason
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeMinutesFlowUseCase
import com.kintmin.domain.secret_mode.usecase.UpdateSecretModeMinutesUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.secret_mode.SecretModeRunner
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeEntry
import com.kintmin.presentation.ui.listening_mode.entry.ListeningModeEntryResult
import com.kintmin.presentation.ui.main.playlist.PlaylistEvent
import com.kintmin.presentation.ui.main.playlist.PlaylistIntent
import com.kintmin.presentation.ui.main.playlist.PlaylistItemUiState
import com.kintmin.presentation.ui.main.playlist.toUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SecretPlaylistViewModel(
    private val secretModeRunner: SecretModeRunner,
    fetchSecretModeEnabledFlowUseCase: FetchSecretModeEnabledFlowUseCase,
    fetchSecretModeMinutesFlowUseCase: FetchSecretModeMinutesFlowUseCase,
    fetchPlaylistsByTypeUseCase: FetchPlaylistsByTypeUseCase,
    fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
    fetchPlaylistViewModeFlowUseCase: FetchPlaylistViewModeFlowUseCase,
    private val updateSecretModeMinutesUseCase: UpdateSecretModeMinutesUseCase,
    private val listeningModeEntry: ListeningModeEntry,
    private val addNewPlaylistUseCase: AddNewPlaylistUseCase,
    private val deletePlaylistUseCase: DeletePlaylistUseCase,
    private val deletePlaylistWithTracksUseCase: DeletePlaylistWithTracksUseCase,
    private val updatePlaylistSequenceUseCase: UpdatePlaylistSequenceUseCase,
    private val updatePlaylistViewModeUseCase: UpdatePlaylistViewModeUseCase,
) : ViewModel() {

    private val eventChannel = Channel<SecretPlaylistEvent>(Channel.BUFFERED)
    val eventFlow = eventChannel.receiveAsFlow()

    private val isReorderBottomSheetVisible = MutableStateFlow(false)

    private val isEnabledFlow = fetchSecretModeEnabledFlowUseCase()

    private val remainingFlow = isEnabledFlow.flatMapLatest { isEnabled ->
        if (!isEnabled) return@flatMapLatest flowOf<Duration?>(null)
        flow {
            while (true) {
                emit(secretModeRunner.remaining)
                delay(1.seconds)
            }
        }
    }

    // 남은 시간만 매초 바뀐다. 목록 매핑과 따로 묶어 매초 다시 하지 않는다.
    private val baseUiStateFlow = combine(
        isEnabledFlow,
        fetchSecretModeMinutesFlowUseCase(),
        fetchPlaylistsByTypeUseCase(PlaylistType.SECRET),
        fetchDownloadTargetPlaylistsFlowUseCase(),
        isReorderBottomSheetVisible,
    ) { isEnabled, minutes, playlists, downloadTarget, isReorderVisible ->
        SecretPlaylistUiState(
            isEnabled = isEnabled,
            minutes = minutes,
            playlists = playlists.map { it.toUiModel(isDownloadTarget = it.id == downloadTarget.targetId) },
            isReorderBottomSheetVisible = isReorderVisible,
        )
    }

    // 비밀 곡을 한 번도 찜하지 않았으면 찜 플레이리스트가 아직 없다. 그때는 입구를 두지 않는다.
    private val libraryFlow = combine(
        fetchPlaylistsByTypeUseCase(PlaylistType.SECRET_TOTAL),
        fetchPlaylistsByTypeUseCase(PlaylistType.SECRET_FAVORITE),
    ) { totals, favorites ->
        listOfNotNull(totals.firstOrNull()?.toUiModel(), favorites.firstOrNull()?.toUiModel())
    }

    val uiState: StateFlow<SecretPlaylistUiState> =
        combine(
            baseUiStateFlow,
            remainingFlow,
            libraryFlow,
            fetchPlaylistViewModeFlowUseCase(),
        ) { base, remaining, library, viewMode ->
            base.copy(remaining = remaining, library = library, viewMode = viewMode)
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SecretPlaylistUiState())

    private val intents = Channel<SecretPlaylistIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: SecretPlaylistIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: SecretPlaylistIntent) {
        when (intent) {
            is SecretPlaylistIntent.OnToggleSecretMode -> toggleSecretMode(intent.isEnabled)
            is SecretPlaylistIntent.OnSelectMinutes -> viewModelScope.launch { updateSecretModeMinutesUseCase(intent.minutes) }
            is SecretPlaylistIntent.OnPlaylistIntent -> handlePlaylistIntent(intent.intent)
        }
    }

    private fun toggleSecretMode(isEnabled: Boolean) {
        if (isEnabled) secretModeRunner.start(uiState.value.minutes.minutes, SecretModeStartReason.USER) else secretModeRunner.end(SecretModeEndReason.USER)
    }

    private fun handlePlaylistIntent(intent: PlaylistIntent) {
        viewModelScope.launch {
            when (intent) {
                is PlaylistIntent.OnClickPlaylistItem ->
                    eventChannel.send(SecretPlaylistEvent.NavigateToPlaylistDetailScreen(intent.playlistInfo.id))
                is PlaylistIntent.OnClickModifyPlaylist ->
                    eventChannel.send(SecretPlaylistEvent.NavigateToPlaylistEditScreen(intent.data.id))
                is PlaylistIntent.OnClickAddPlaylist ->
                    eventChannel.send(SecretPlaylistEvent.NavigateToPlaylistAddScreen(intent.data.id, intent.data.name))
                is PlaylistIntent.MakeNewPlaylist -> addNewPlaylistUseCase(intent.title, PlaylistType.SECRET).onFailure {
                    eventChannel.send(SecretPlaylistEvent.ShowToast(PlaylistEvent.MAKE_FAILED_MESSAGE))
                }
                is PlaylistIntent.OnClickDeletePlaylist -> deletePlaylistUseCase(intent.data.id).onFailure {
                    eventChannel.send(SecretPlaylistEvent.ShowToast(PlaylistEvent.DELETE_FAILED_MESSAGE))
                }
                is PlaylistIntent.OnClickDeletePlaylistWithTracks ->
                    deletePlaylistWithTracksUseCase(intent.data.id).onFailure {
                        eventChannel.send(SecretPlaylistEvent.ShowToast(PlaylistEvent.DELETE_FAILED_MESSAGE))
                    }
                is PlaylistIntent.OnClickListeningMode -> enterListeningMode(intent.data, confirmed = false)
                is PlaylistIntent.OnConfirmListeningMode -> enterListeningMode(intent.data, confirmed = true)
                PlaylistIntent.OnClickShowReorderBottomSheet -> isReorderBottomSheetVisible.value = true
                PlaylistIntent.OnDismissReorderBottomSheet -> isReorderBottomSheetVisible.value = false
                is PlaylistIntent.OnReorderPlaylist -> updatePlaylistSequenceUseCase(intent.orderedIds).onFailure {
                    // 쓰기가 실패하면 DB 가 그대로라 Flow 가 재방출되지 않는다. 말해 주지 않으면
                    // 시트는 새 순서를, 격자는 옛 순서를 동시에 보여준다.
                    eventChannel.send(SecretPlaylistEvent.ShowToast(PlaylistEvent.REORDER_FAILED_MESSAGE))
                }
                is PlaylistIntent.OnSelectViewMode -> updatePlaylistViewModeUseCase(intent.viewMode).onFailure {
                    eventChannel.send(SecretPlaylistEvent.ShowToast(PlaylistEvent.VIEW_MODE_FAILED_MESSAGE))
                }
            }
        }
    }

    private suspend fun enterListeningMode(data: PlaylistItemUiState, confirmed: Boolean) {
        val event = when (listeningModeEntry.enter(data.id, confirmed)) {
            ListeningModeEntryResult.ENTER -> SecretPlaylistEvent.NavigateToListeningModeScreen
            ListeningModeEntryResult.ASK -> SecretPlaylistEvent.ConfirmListeningMode(data)
            ListeningModeEntryResult.FAILED -> SecretPlaylistEvent.ShowToast(ListeningModeEntry.PLAY_FAILED_MESSAGE)
        }
        eventChannel.send(event)
    }
}
