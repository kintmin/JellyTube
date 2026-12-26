package com.kintmin.presentation

import com.kintmin.presentation.navigation.NavigationEvent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.audio_media.usecase.ImportSharedAudioMediaUseCase
import com.kintmin.domain.backup.usecase.BackupIfDueUseCase
import com.kintmin.domain.device_transfer.usecase.ClearStaleMigrationStagingUseCase
import com.kintmin.domain.listening_mode.usecase.ReportAbnormalListeningModeExitUseCase
import com.kintmin.domain.playback.usecase.FetchIsPlaybackRepeatingFlowUseCase
import com.kintmin.domain.playback.usecase.FetchIsPlaybackShufflingFlowUseCase
import com.kintmin.domain.playback.usecase.FetchPlaybackPitchSemitoneFlowUseCase
import com.kintmin.domain.playback.usecase.FetchPlaybackSpeedFlowUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.EnsureSystemPlaylistsUseCase
import com.kintmin.domain.playlist.usecase.FetchPlaylistsByTypeUseCase
import com.kintmin.domain.secret_mode.model.SecretModeEndReason
import com.kintmin.domain.secret_mode.usecase.EndSecretModeUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretAudioMediaIdListFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.model.DebugLog
import com.kintmin.log.model.ErrorLog
import com.kintmin.presentation.deeplink.DeepLinkParser
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.platform.continueInBackgroundWhile
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.background_work.RunningTaskMonitor
import com.kintmin.presentation.port.background_work.RunningTask
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * Compose 밖에서 들어오는 딥링크를 화면과 같은 인스턴스로 넘겨야 해서 한 벌만 잡는다.
 *
 * 여기 오는 intent 는 사용자가 누른 것이 아니라 OS 가 보낸 것이라(딥링크·공유받기·백그라운드
 * 전환) `ThrottledIntent` 를 붙이지 않는다 — 같은 링크를 다시 여는 것을 연타로 보면 안 된다.
 */
class AppViewModel(
    private val playbackController: PlaybackController,
    private val importSharedAudioMediaUseCase: ImportSharedAudioMediaUseCase,
    private val ensureSystemPlaylistsUseCase: EnsureSystemPlaylistsUseCase,
    private val fetchIsPlaybackRepeatingFlowUseCase: FetchIsPlaybackRepeatingFlowUseCase,
    private val fetchIsPlaybackShufflingFlowUseCase: FetchIsPlaybackShufflingFlowUseCase,
    private val fetchPlaybackSpeedFlowUseCase: FetchPlaybackSpeedFlowUseCase,
    private val fetchPlaybackPitchSemitoneFlowUseCase: FetchPlaybackPitchSemitoneFlowUseCase,
    private val fetchSecretModeEnabledFlowUseCase: FetchSecretModeEnabledFlowUseCase,
    private val endSecretModeUseCase: EndSecretModeUseCase,
    private val fetchPlaylistsByTypeUseCase: FetchPlaylistsByTypeUseCase,
    private val fetchSecretAudioMediaIdListFlowUseCase: FetchSecretAudioMediaIdListFlowUseCase,
    private val backupIfDueUseCase: BackupIfDueUseCase,
    private val clearStaleMigrationStagingUseCase: ClearStaleMigrationStagingUseCase,
    private val reportAbnormalListeningModeExitUseCase: ReportAbnormalListeningModeExitUseCase,
    private val runningTaskMonitor: RunningTaskMonitor,
    private val appLog: AppLog,
) : ViewModel() {

    private val eventChannel = Channel<NavigationEvent>(capacity = 8)
    val eventFlow = eventChannel.receiveAsFlow()

    /** 비밀모드가 끝나 메인까지 걷어야 하는지. 화면이 다 걷었다고 알려 올 때까지 참으로 남는다. */
    private val _mustLeaveSecretScreens = MutableStateFlow(false)
    val mustLeaveSecretScreens: StateFlow<Boolean> = _mustLeaveSecretScreens.asStateFlow()

    /** 앱 전환 화면의 미리보기를 가릴지. 비밀모드가 끝나도 비밀 화면을 다 걷을 때까지 참으로 남는다. */
    private val _mustHideAppPreview = MutableStateFlow(true)
    val mustHideAppPreview: StateFlow<Boolean> = _mustHideAppPreview.asStateFlow()

    init {
        viewModelScope.launch {
            ensureSystemPlaylistsUseCase()
                .onFailure { appLog.sendErrorLog(ErrorLog("AppViewModel", "시스템 플레이리스트 보장 실패", it)) }
            // 비밀모드 중에 앱이 죽으면 다운로드 대상이 비밀 플레이리스트로 남는다. 켜져 있으면
            // 재생이 프로세스를 살려 둔 채 화면만 다시 뜬 것이라 끄지 않는다.
            if (!fetchSecretModeEnabledFlowUseCase().value) endSecretModeUseCase(SecretModeEndReason.APP_LAUNCH)
        }
        viewModelScope.launch { reportAbnormalListeningModeExitUseCase() }
        applyPlaybackSettings()
        leaveSecretScreensWhenSecretModeEnds()
    }

    private fun leaveSecretScreensWhenSecretModeEnds() {
        // 첫 값도 받는다. 프로세스가 죽은 뒤 복원된 화면 스택에 비밀 화면이 남아 있을 수 있다.
        fetchSecretModeEnabledFlowUseCase().onEach { isEnabled ->
            if (isEnabled) _mustHideAppPreview.value = true else _mustLeaveSecretScreens.value = true
        }.launchIn(viewModelScope)
    }

    private suspend fun secretPlaylistIds(): Set<Int> =
        PlaylistType.entries.filter { it.isSecret }
            .flatMapTo(HashSet()) { type -> fetchPlaylistsByTypeUseCase(type).first().map { it.id } }

    private fun applyPlaybackSettings() {
        fetchIsPlaybackRepeatingFlowUseCase().onEach(playbackController::setRepeatMode).launchIn(viewModelScope)
        fetchIsPlaybackShufflingFlowUseCase().onEach(playbackController::setShuffleMode).launchIn(viewModelScope)
        fetchPlaybackSpeedFlowUseCase().onEach(playbackController::setPlaybackSpeed).launchIn(viewModelScope)
        fetchPlaybackPitchSemitoneFlowUseCase().onEach(playbackController::setPlaybackPitchSemitone).launchIn(viewModelScope)
    }

    private val intents = Channel<AppIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: AppIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: AppIntent) {
        when (intent) {
            AppIntent.InitializeMediaController -> initializeMediaController()
            is AppIntent.HandleDeepLink -> handleDeepLink(intent.url)
            is AppIntent.ImportSharedAudio -> importSharedAudio(intent.fileIdentifiers)
            AppIntent.OnAppBackground -> onAppBackground()
            AppIntent.OnSecretScreensLeft -> onSecretScreensLeft()
        }
    }

    private fun onSecretScreensLeft() {
        _mustLeaveSecretScreens.value = false
        _mustHideAppPreview.value = fetchSecretModeEnabledFlowUseCase().value
    }

    private fun onAppBackground() {
        backupIfDue()
        clearStaleStaging()
    }

    private fun backupIfDue() {
        viewModelScope.launch {
            continueInBackgroundWhile { backupIfDueUseCase(Clock.System.now().toEpochMilliseconds()) }
        }
    }

    /**
     * 복원을 포기한 사용자는 복원 화면에 다시 오지 않으므로 화면에 걸면 정작 비워야 할 사람에게
     * 닿지 않는다. 시작이 아니라 가려질 때 보는 것은 앱 시작 시간에 디스크 훑기를 얹지 않으려는 것이다.
     */
    private fun clearStaleStaging() {
        viewModelScope.launch {
            continueInBackgroundWhile {
                // 복원은 화면을 나가도 돈다. 파일 나이는 이어 받기가 첫 곡을 내려놓기 전까지 옛날이라,
                // 도는 중에 비우면 복원이 건너뛰기로 센 곡을 반영 전에 지워 복원 전체가 실패한다.
                if (RunningTask.BACKUP_RESTORE in runningTaskMonitor.runningTasks()) return@continueInBackgroundWhile
                clearStaleMigrationStagingUseCase(Clock.System.now().toEpochMilliseconds())
                    .onFailure { appLog.sendErrorLog(ErrorLog("AppViewModel", "오래된 임시 파일 정리 실패", it)) }
            }
        }
    }

    private fun initializeMediaController() {
        playbackController.initialize()
    }

    /** 앱 밖에서 들어온 주소를 받는 유일한 입구. 우리 주소가 아니면 조용히 아무 일도 하지 않는다. */
    private fun handleDeepLink(url: String) {
        viewModelScope.launch {
            // 비밀 화면인지는 걷기를 마친 뒤에 가린다. 기다리는 사이에 꺼질 수 있다.
            awaitSecretScreensLeft()
            DeepLinkParser.parse(
                url = url,
                playingPlaylistId = playbackController.currentPlaylistId,
                playingMediaId = playbackController.playingMediaItem?.mediaId?.toIntOrNull(),
            ).let { events ->
                if (events.isEmpty()) log("우리 주소가 아니거나 형식이 틀림: $url")
                // 비밀 플레이리스트 뒤에 쌓이는 곡 상세도 그 플레이리스트의 것이다. 거기서부터 버린다.
                val hiddenIndex = events.indexOfFirst { it.isHiddenSecret() }
                if (hiddenIndex >= 0) log("비밀 화면이라 ${hiddenIndex}번째 이동부터 버림: $url")
                if (hiddenIndex < 0) events else events.take(hiddenIndex)
            }.also { events ->
                if (events.isNotEmpty()) log("받음: $url → ${events.joinToString()}")
            }.forEach { navigationEvent ->
                eventChannel.send(navigationEvent)
            }
        }
    }

    // 걷기보다 먼저 옮기면 옮긴 화면까지 걷힌다.
    private suspend fun awaitSecretScreensLeft() {
        _mustLeaveSecretScreens.first { !it }
    }

    private suspend fun NavigationEvent.isHiddenSecret(): Boolean {
        if (fetchSecretModeEnabledFlowUseCase().value) return false
        return when (this) {
            is NavigationEvent.NavigateToPlaylistContent -> playlistId in secretPlaylistIds()
            is NavigationEvent.NavigateToPlaylistAdd -> playlistId in secretPlaylistIds()
            is NavigationEvent.NavigateToAudioMedia -> audioMediaId in secretAudioMediaIds()
            is NavigationEvent.NavigateToLyricsViewer -> audioMediaId in secretAudioMediaIds()
            else -> false
        }
    }

    private fun log(message: String) = appLog.sendDebugLog(DebugLog("DeepLink", message))

    private suspend fun secretAudioMediaIds(): List<Int> = fetchSecretAudioMediaIdListFlowUseCase().first()

    private fun importSharedAudio(fileIdentifiers: List<String>) {
        if (fileIdentifiers.isEmpty()) return

        viewModelScope.launch {
            fileIdentifiers.forEach { fileIdentifier ->
                importSharedAudioMediaUseCase(fileIdentifier)
            }
            awaitSecretScreensLeft()
            eventChannel.send(NavigationEvent.NavigateToMainPlaylistsTab)
        }
    }
}
