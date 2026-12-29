package com.kintmin.presentation.ui.data_migration_receive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.device_transfer.model.MigrationChoice
import com.kintmin.domain.device_transfer.model.MigrationDeclinedException
import com.kintmin.domain.device_transfer.model.MigrationEndpoint
import com.kintmin.domain.device_transfer.model.MigrationFailure
import com.kintmin.domain.device_transfer.model.MigrationFailureReason
import com.kintmin.domain.device_transfer.model.MigrationPairCode
import com.kintmin.domain.device_transfer.model.MigrationPairRejectedException
import com.kintmin.domain.device_transfer.model.MigrationPreview
import com.kintmin.domain.device_transfer.model.MigrationProgress
import com.kintmin.domain.device_transfer.model.MigrationSessionExpiredException
import com.kintmin.domain.device_transfer.model.MigrationSourceBusyException
import com.kintmin.domain.device_transfer.model.MigrationSourceClosedException
import com.kintmin.domain.device_transfer.model.MigrationStage
import com.kintmin.domain.device_transfer.model.MigrationSummary
import com.kintmin.domain.device_transfer.model.MigrationVersionMismatchException
import com.kintmin.domain.device_transfer.usecase.ClearMigrationStagingUseCase
import com.kintmin.domain.device_transfer.usecase.PairMigrationSourceUseCase
import com.kintmin.domain.device_transfer.usecase.ReceiveMigrationDataUseCase
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.usecase.AddNewPlaylistUseCase
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.presentation.app_scope.SecretModeRunner
import com.kintmin.presentation.component.bottom_sheet.DownloadPlaylistUiState
import com.kintmin.presentation.component.list.FailureItem
import com.kintmin.presentation.extension.toText
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.background_work.MigrationReceiveKeepAlive
import com.kintmin.presentation.port.background_work.RunningTaskMonitor
import com.kintmin.presentation.port.local_network.MigrationSource
import com.kintmin.presentation.port.local_network.MigrationSourceDiscovery
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DataMigrationReceiveViewModel constructor(
    private val migrationSourceDiscovery: MigrationSourceDiscovery,
    private val pairMigrationSourceUseCase: PairMigrationSourceUseCase,
    private val receiveMigrationDataUseCase: ReceiveMigrationDataUseCase,
    private val clearMigrationStagingUseCase: ClearMigrationStagingUseCase,
    private val runningWorkMonitor: RunningTaskMonitor,
    private val migrationReceiveKeepAlive: MigrationReceiveKeepAlive,
    private val fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase,
    private val addNewPlaylistUseCase: AddNewPlaylistUseCase,
    private val secretModeRunner: SecretModeRunner,
    fetchSecretModeEnabledFlowUseCase: FetchSecretModeEnabledFlowUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataMigrationReceiveUiState(isSecretModeEnabled = fetchSecretModeEnabledFlowUseCase().value))
    val uiState: StateFlow<DataMigrationReceiveUiState> = _uiState.asStateFlow()

    private val _eventFlow = Channel<DataMigrationReceiveEvent>(Channel.BUFFERED)
    val eventFlow: Flow<DataMigrationReceiveEvent> = _eventFlow.receiveAsFlow()

    private var endpoint: MigrationEndpoint? = null

    private var token: String? = null

    private var runJob: Job? = null

    /** 찾기와 고르기는 화면을 덮어쓰므로 마지막 하나만 남긴다. */
    private var discoveryJob: Job? = null

    /** 확인 화면이 떠 있는 동안 받기가 여기서 멈춰 기다린다. */
    private var pendingChoice: CompletableDeferred<MigrationChoice?>? = null

    /** 결과 화면에서 알릴 값. 받기로 고른 순간 확정된다. */
    private var acceptedSecretPlaylistCount = 0

    private val intents = Channel<DataMigrationReceiveIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: DataMigrationReceiveIntent) { intents.trySend(intent) }

    private fun handleIntent(intent: DataMigrationReceiveIntent) {
        when (intent) {
            DataMigrationReceiveIntent.OnClickSearch -> search()
            is DataMigrationReceiveIntent.OnSelectSource -> if (intent.source.isCompatible) {
                discover { resolve(intent.source) }
            }
            is DataMigrationReceiveIntent.OnChangeCode -> _uiState.update { state ->
                state.copy(code = intent.code.filter(Char::isDigit).take(MigrationPairCode.LENGTH))
            }
            DataMigrationReceiveIntent.OnClickConnect -> connect()
            DataMigrationReceiveIntent.OnClickRetry -> if (token != null) run() else search()
            is DataMigrationReceiveIntent.OnToggleMergePlaylist -> updateConfirming { confirming ->
                confirming.copy(
                    playlists = confirming.playlists.map {
                        if (it.sourceId == intent.sourceId) it.copy(isMerging = !it.isMerging) else it
                    },
                )
            }
            is DataMigrationReceiveIntent.OnClickMergeAll -> updateConfirming { confirming ->
                confirming.copy(
                    playlists = confirming.playlists.map {
                        if (it.isConflicting) it.copy(isMerging = intent.isMerging) else it
                    },
                )
            }
            is DataMigrationReceiveIntent.OnSelectDestinationPlaylist -> updateConfirming { confirming ->
                confirming.copy(
                    destinationCandidates = confirming.destinationCandidates.map {
                        it.copy(isSelected = it.id == intent.playlistId)
                    },
                )
            }
            is DataMigrationReceiveIntent.OnCreateDestinationPlaylist -> createDestinationPlaylist(intent.title, intent.type)
            is DataMigrationReceiveIntent.OnToggleAcceptSecret -> updateConfirming {
                it.copy(acceptsSecret = intent.accepts)
            }
            DataMigrationReceiveIntent.OnClickStartReceive -> startReceive()
            DataMigrationReceiveIntent.OnDeclineReceive -> decline()
            DataMigrationReceiveIntent.OnConfirmExit -> exit()
        }
    }

    private fun search() {
        token = null
        endpoint = null
        _uiState.update { it.copy(phase = DataMigrationReceivePhase.Searching, source = null) }
        discover {
            val runningTasks = runningWorkMonitor.runningTasks()
            if (runningTasks.isNotEmpty()) {
                updatePhase(DataMigrationReceivePhase.Blocked(runningTasks))
                return@discover
            }
            val sources = migrationSourceDiscovery.discover()
            currentCoroutineContext().ensureActive()
            val only = sources.singleOrNull()
            when {
                sources.isEmpty() -> updatePhase(DataMigrationReceivePhase.NotFound)
                only != null && only.isCompatible -> resolve(only)
                else -> updatePhase(DataMigrationReceivePhase.SelectSource(sources))
            }
        }
    }

    private suspend fun resolve(source: MigrationSource) {
        _uiState.update { it.copy(phase = DataMigrationReceivePhase.Searching, source = source) }
        val resolved = migrationSourceDiscovery.resolve(source)
        currentCoroutineContext().ensureActive()
        endpoint = resolved
        updatePhase(if (endpoint != null) DataMigrationReceivePhase.CodeInput() else DataMigrationReceivePhase.NotFound)
    }

    // iOS 브릿지는 취소돼도 결과가 올 때까지 돌아오지 않는다. [block] 은 결과를 받을 때마다 ensureActive 로 확인한다.
    private fun discover(block: suspend () -> Unit) {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch { block() }
    }

    private fun connect() {
        val endpoint = endpoint ?: return search()
        if (!_uiState.value.canConnect) return
        updatePhase(DataMigrationReceivePhase.Pairing)
        viewModelScope.launch {
            pairMigrationSourceUseCase(endpoint, _uiState.value.code)
                .onSuccess { issued ->
                    token = issued
                    run()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(code = "", phase = DataMigrationReceivePhase.CodeInput(error.toMessage())) }
                }
        }
    }

    /**
     * 받는 쪽은 비밀을 받으려고 비밀모드를 켜지 않는다. 다만 **쓰던 비밀모드가 이미 켜져 있으면**
     * 받는 동안 시계를 멈춘다 — 전송 중에 꺼지면 화면 스택이 메인까지 걷혀 받기가 통째로 끊긴다.
     * 확인 화면에서 고르는 동안에는 흐른다. 받기를 시작할 때 멈춘다.
     *
     * 멈춘 채로 두면 영영 켜져 있으므로 끝나는 길이 어디든 [resumeSecretMode] 가 다시 감는다.
     */
    private fun pauseSecretMode() {
        secretModeRunner.pause()
    }

    private fun resumeSecretMode() {
        secretModeRunner.resume()
    }

    private fun run() {
        val endpoint = endpoint ?: return search()
        val token = token ?: return search()
        if (_uiState.value.phase is DataMigrationReceivePhase.Running) return

        _uiState.update {
            it.copy(
                phase = DataMigrationReceivePhase.Running,
                stages = DataMigrationStageKind.entries.map { kind -> DataMigrationStageItem(kind, DataMigrationStageStatus.PENDING) },
            )
        }
        runJob = viewModelScope.launch {
            // 찾은 뒤 다시 시도하기 전까지 PC 수신 등이 새로 켜졌을 수 있다. 받는 중에는 DB 를 바꾸면 안 된다.
            val runningTasks = runningWorkMonitor.runningTasks()
            if (runningTasks.isNotEmpty()) {
                updatePhase(DataMigrationReceivePhase.Blocked(runningTasks))
                return@launch
            }
            migrationReceiveKeepAlive.keepAlive {
                receiveMigrationDataUseCase(
                    endpoint = endpoint,
                    token = token,
                    onProgress = { progress -> updateStage(progress.toStageItem()) },
                    confirm = ::askChoice,
                )
            }
                .onSuccess { summary -> finish(summary) }
                .onFailure { error -> interrupt(error) }
        }
    }

    /** 받는 사람의 답을 기다린다. 화면을 떠나면 이 코루틴이 취소돼 함께 끝난다. */
    private suspend fun askChoice(preview: MigrationPreview): MigrationChoice? {
        val targets = if (preview.needsAudioMediaDestination) {
            fetchDownloadTargetPlaylistsFlowUseCase().first()
        } else {
            null
        }
        val allowsSecretDestination = preview.newMelodyProjectCount + preview.existingMelodyProjectCount == 0
        val deferred = CompletableDeferred<MigrationChoice?>()
        pendingChoice = deferred
        updatePhase(
            DataMigrationReceivePhase.Confirming(
                newAudioMediaCount = preview.newAudioMediaCount,
                playlists = preview.playlists.map { playlist ->
                    DataMigrationConfirmPlaylistItem(
                        sourceId = playlist.sourceId,
                        name = playlist.name,
                        audioMediaCount = playlist.audioMediaCount,
                        isSecret = playlist.isSecret,
                        isConflicting = playlist.isConflicting,
                        // 기본은 따로 만들기다. 남의 플레이리스트가 내 것에 섞이는 쪽이 되돌리기 어렵다.
                        isMerging = false,
                    )
                },
                secretPlaylistCount = preview.secretPlaylistCount,
                receiveBytesWithSecret = preview.receiveBytesWithSecret,
                receiveBytesWithoutSecret = preview.receiveBytesWithoutSecret,
                availableStorageBytes = preview.availableStorageBytes,
                newMelodyProjectCount = preview.newMelodyProjectCount,
                existingMelodyProjectCount = preview.existingMelodyProjectCount,
                allowsSecretDestination = allowsSecretDestination,
                destinationCandidates = targets?.selectable.orEmpty().filter { allowsSecretDestination || !it.type.isSecret }.map {
                    DownloadPlaylistUiState(
                        id = it.id,
                        name = it.name,
                        isSelected = it.id == targets?.targetId,
                        isSecret = it.type.isSecret,
                        isUncategorized = it.type == PlaylistType.UNCATEGORIZED,
                    )
                },
            ),
        )
        return deferred.await().also { pendingChoice = null }
    }

    private fun startReceive() {
        val confirming = _uiState.value.phase as? DataMigrationReceivePhase.Confirming ?: return
        acceptedSecretPlaylistCount = if (confirming.acceptsSecret) confirming.secretPlaylistCount else 0
        updatePhase(DataMigrationReceivePhase.Running)
        pauseSecretMode()
        pendingChoice?.complete(
            MigrationChoice(
                mergingPlaylistSourceIds = confirming.mergingSourceIds,
                audioMediaDestinationPlaylistId = confirming.destinationPlaylistId,
                includesSecret = confirming.acceptsSecret,
            ),
        )
    }

    private fun decline() {
        pendingChoice?.complete(null)
    }

    private fun createDestinationPlaylist(title: String, type: PlaylistType) {
        viewModelScope.launch {
            addNewPlaylistUseCase(title, type)
                .onSuccess { playlistId ->
                    updateConfirming { confirming ->
                        confirming.copy(
                            destinationCandidates = confirming.destinationCandidates.map { it.copy(isSelected = false) } +
                                DownloadPlaylistUiState(
                                    id = playlistId,
                                    name = title,
                                    isSelected = true,
                                    isSecret = type.isSecret,
                                    isUncategorized = false,
                                ),
                        )
                    }
                }
                .onFailure {
                    _eventFlow.send(
                        DataMigrationReceiveEvent.ShowToast("플레이리스트를 만들지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."),
                    )
                }
        }
    }

    private fun updateConfirming(transform: (DataMigrationReceivePhase.Confirming) -> DataMigrationReceivePhase.Confirming) {
        val confirming = _uiState.value.phase as? DataMigrationReceivePhase.Confirming ?: return
        updatePhase(transform(confirming))
    }

    private fun finish(summary: MigrationSummary) {
        resumeSecretMode()
        _uiState.update { state ->
            state.copy(
                phase = DataMigrationReceivePhase.Finished(
                    newAudioMediaCount = summary.newAudioMediaCount,
                    newPlaylistCount = summary.newPlaylistCount,
                    redownloadedCount = summary.redownloadedCount,
                    failures = summary.failures.map { it.toItem() },
                    secretPlaylistCount = acceptedSecretPlaylistCount,
                    newMelodyProjectCount = summary.newMelodyProjectCount,
                ),
                stages = state.stages.map { it.copy(status = DataMigrationStageStatus.DONE) },
            )
        }
    }

    private fun interrupt(error: Throwable) {
        resumeSecretMode()
        // 받지 않기로 한 것은 실패가 아니다. 받은 파일도 없으므로 코드 입력으로만 돌아간다.
        if (error is MigrationDeclinedException) {
            _uiState.update { it.copy(code = "", stages = emptyList(), phase = DataMigrationReceivePhase.CodeInput()) }
            return
        }
        if (error is MigrationSessionExpiredException) {
            token = null
            _uiState.update {
                it.copy(code = "", stages = emptyList(), phase = DataMigrationReceivePhase.CodeInput(error.toMessage()))
            }
            return
        }
        _uiState.update { state ->
            state.copy(
                phase = DataMigrationReceivePhase.Interrupted(error.toMessage()),
                stages = state.stages.map {
                    if (it.status == DataMigrationStageStatus.IN_PROGRESS) it.copy(status = DataMigrationStageStatus.FAILED) else it
                },
            )
        }
    }

    private fun exit() {
        val phase = _uiState.value.phase
        viewModelScope.launch {
            if (phase is DataMigrationReceivePhase.Confirming) {
                // 확인 화면에서 나가는 것은 받지 않기와 같다. 취소로 끊으면 보내는 기기에 알리지
                // 못해, 그쪽은 토큰을 쥔 채 남고 새 코드를 받기 전에는 다시 연결되지 않는다.
                pendingChoice?.complete(null)
                runJob?.join()
            } else {
                // 받던 파일을 지우기 전에 받기를 먼저 멈춘다. 반영 중이었다면 트랜잭션째 되돌아간다.
                runJob?.cancelAndJoin()
            }
            // 다시 시도하지 않고 나가면 받아 둔 임시 파일은 쓸 데가 없다. 끝났으면 이미 지웠다.
            if (phase !is DataMigrationReceivePhase.Finished) {
                clearMigrationStagingUseCase()
            }
            _eventFlow.send(DataMigrationReceiveEvent.NavigateToBack)
        }
    }

    /** 이번 단계보다 앞선 단계는 끝난 것이다. */
    private fun updateStage(item: DataMigrationStageItem) {
        _uiState.update { state ->
            state.copy(
                stages = state.stages.map {
                    when {
                        it.kind == item.kind -> item
                        it.kind.ordinal < item.kind.ordinal -> it.copy(status = DataMigrationStageStatus.DONE)
                        else -> it
                    }
                },
            )
        }
    }

    private fun updatePhase(phase: DataMigrationReceivePhase) {
        _uiState.update { it.copy(phase = phase) }
    }

    private fun MigrationProgress.toStageItem() = DataMigrationStageItem(
        kind = when (stage) {
            MigrationStage.CLEANUP -> DataMigrationStageKind.CLEANUP
            MigrationStage.PLANNING -> DataMigrationStageKind.PLANNING
            MigrationStage.REDOWNLOAD -> DataMigrationStageKind.REDOWNLOAD
            MigrationStage.TRANSFER -> DataMigrationStageKind.TRANSFER
            MigrationStage.APPLY -> DataMigrationStageKind.APPLY
        },
        status = DataMigrationStageStatus.IN_PROGRESS,
        doneCount = doneCount,
        totalCount = totalCount,
        receivedBytes = receivedBytes,
        totalBytes = totalBytes,
    )

    override fun onCleared() {
        // 받는 중에 화면을 떠나도 멈춰 둔 시계는 되돌아가야 한다. 전송이 끝날 때 끄는 것이 아니라
        // 다시 감는 것뿐이라 결과 화면은 그대로 남는다.
        resumeSecretMode()
    }

    private fun MigrationFailure.toItem() = FailureItem(
        audioMediaName = audioMediaName,
        reason = downloadCause?.takeIf { it != DownloadFailureCause.UNKNOWN }?.toText() ?: reason.toText(),
        isRetryable = isRetryable,
    )

    private fun MigrationFailureReason.toText(): String = when (this) {
        MigrationFailureReason.UNSUPPORTED_FORMAT -> "이 기기에서 재생할 수 없는 형식"
        MigrationFailureReason.REDOWNLOAD_FAILED -> "원본에서 다시 받을 수 없음"
        MigrationFailureReason.MISSING_ON_SENDER -> "보내는 기기에 음원 파일이 없음"
        MigrationFailureReason.TRANSFER_FAILED -> "전송 실패"
        MigrationFailureReason.MELODY_MATERIAL_MISSING_ON_SENDER -> "프로젝트에 얹은 음원의 파일이 보내는 기기에 없음"
        MigrationFailureReason.MELODY_MATERIAL_TRANSFER_FAILED -> "프로젝트에 얹은 음원 전송 실패"
        MigrationFailureReason.NOT_RESTORABLE -> "원본이 유튜브 링크가 아니라 다시 받을 수 없음"
        // 받은 곡은 앱 파일이 되어 기기 파일을 찾지 않는다. 사유가 공유돼 when 이 요구한다.
        MigrationFailureReason.DEVICE_AUDIO_NOT_FOUND -> "이 기기에서 원본 파일을 찾지 못함"
    }

    private fun Throwable.toMessage(): String = when (this) {
        is MigrationPairRejectedException -> "코드가 맞지 않습니다. 보내는 기기 화면의 코드를 확인하고, 계속 안 되면 보내는 기기에서 새 코드를 받아 주세요."
        is MigrationSourceBusyException -> "이 보내는 기기는 이미 연결된 기기에 데이터를 보내고 있습니다. 이 기기가 연결했던 것이라면 보내는 기기에서 보내기를 멈추고 새 코드를 받아 입력해 주세요."
        is MigrationSourceClosedException -> "보내는 기기의 보내기 화면이 닫혔거나 코드를 여러 번 틀려 잠겼습니다. 보내는 기기에서 새 코드를 받아 입력해 주세요."
        is MigrationVersionMismatchException -> message.orEmpty()
        is MigrationSessionExpiredException -> "보내는 기기와의 연결이 끊겼습니다. 보내는 기기 화면에 보이는 코드를 다시 입력해 주세요. 받은 파일은 이어서 받습니다."
        else -> "연결이 끊겼습니다. 두 기기가 같은 Wi-Fi에 있고 보내는 기기의 보내기 화면이 열려 있는지 확인한 뒤 다시 시도해 주세요. 받은 파일은 이어서 받습니다."
    }
}
