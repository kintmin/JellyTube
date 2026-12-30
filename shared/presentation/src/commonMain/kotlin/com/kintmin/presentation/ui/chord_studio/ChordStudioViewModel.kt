package com.kintmin.presentation.ui.chord_studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.rule.after
import com.kintmin.domain.chord_studio.rule.browse
import com.kintmin.domain.chord_studio.rule.changingForm
import com.kintmin.domain.chord_studio.rule.continuedBy
import com.kintmin.domain.chord_studio.rule.firstBetween
import com.kintmin.domain.chord_studio.rule.hasMelody
import com.kintmin.domain.chord_studio.rule.hasRoom
import com.kintmin.domain.chord_studio.rule.hasSoundAhead
import com.kintmin.domain.chord_studio.rule.heading
import com.kintmin.domain.chord_studio.rule.lengthening
import com.kintmin.domain.chord_studio.rule.moving
import com.kintmin.domain.chord_studio.rule.movingSkeleton
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.place
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.recommendTunes
import com.kintmin.domain.chord_studio.rule.redrawTune
import com.kintmin.domain.chord_studio.rule.removing
import com.kintmin.domain.chord_studio.rule.replacing
import com.kintmin.domain.chord_studio.rule.singTune
import com.kintmin.domain.chord_studio.rule.splitting
import com.kintmin.domain.chord_studio.rule.withRootBass
import com.kintmin.domain.chord_studio.rule.withSmoothBass
import com.kintmin.domain.chord_studio.usecase.FetchSongOptionsExpandedFlowUseCase
import com.kintmin.domain.chord_studio.usecase.UpdateSongOptionsExpandedUseCase
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.usecase.CreateMelodyProjectUseCase
import com.kintmin.domain.melody_studio.usecase.ReleaseMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.ReserveMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.SuggestMelodySongNameUseCase
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.mvi.EditHistory
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.background_work.StartMelodySave
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.BassMotion
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.BrowsedSongs
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import com.kintmin.presentation.ui.chord_studio.text.label
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class ChordStudioViewModel(
    private val melodyPlayer: MelodyPlayer,
    private val playbackController: PlaybackController,
    private val suggestMelodySongNameUseCase: SuggestMelodySongNameUseCase,
    private val createMelodyProjectUseCase: CreateMelodyProjectUseCase,
    private val reserveMelodySaveUseCase: ReserveMelodySaveUseCase,
    private val releaseMelodySaveUseCase: ReleaseMelodySaveUseCase,
    private val startMelodySave: StartMelodySave,
    private val notificationNotice: NotificationNotice,
    private val fetchSongOptionsExpandedFlowUseCase: FetchSongOptionsExpandedFlowUseCase,
    private val updateSongOptionsExpandedUseCase: UpdateSongOptionsExpandedUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChordStudioUiState())
    val uiState: StateFlow<ChordStudioUiState> = _uiState.asStateFlow()

    private val _songPosition = MutableStateFlow(Duration.ZERO)

    /** 펼친 곡에서 듣는 자리. [uiState] 에 두면 폴링할 때마다 추천과 펼친 곡을 다시 계산한다. */
    val songPosition: StateFlow<Duration> = _songPosition.asStateFlow()

    /** 재생하다가 듣는 자리를 끄는 중. 손을 떼면 그 자리부터 이어 튼다. */
    private var isSeekingWhilePlaying = false

    private val eventChannel = Channel<ChordStudioEvent>(Channel.BUFFERED)
    val eventFlow: Flow<ChordStudioEvent> = eventChannel.receiveAsFlow()

    /** 만들던 곡에 든 음원의 소리. */
    private var pcmOf: (MelodyMaterial) -> MelodyPcm? = { null }

    /** 소리를 바꾸면 다시 들려줄 것. */
    private var heardSample: ChordSample? = null

    /** 마지막에 들려줄 때 쓴 우연. 붙일 때 새로 뽑으면 들은 것과 다른 음이 붙는다. */
    private val heardSeeds = mutableMapOf<ChordSample, Int>()
    private var soundingFollower: Job? = null
    private var history = EditHistory<Step>()

    /** 테마마다 다음에 바꿔 들려줄 곡. */
    private val songBrowsers = mutableMapOf<SongTheme, Iterator<ChordSample.Varied>>()

    /** 변주와 멜로디까지 통째로 갈아 끼울 때마다 새것이 된다. */
    private var song = Song(theme = null)

    private val intents = Channel<ChordStudioIntent>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            fetchSongOptionsExpandedFlowUseCase().collect { isExpanded -> _uiState.update { it.copy(isSongOptionsExpanded = isExpanded) } }
        }
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: ChordStudioIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ChordStudioIntent) {
        when (intent) {
            is ChordStudioIntent.OnOpenPlacement -> {
                pcmOf = intent.pcmOf
                stop()
                val section = intent.placement.section
                when {
                    // 화면이 다시 만들어진 것뿐이면 고치던 것을 지킨다.
                    intent.placement == _uiState.value.placement -> Unit
                    section == null -> moveTo(intent.placement)
                    else -> reopen(intent.placement, section, intent.link)
                }
            }

            ChordStudioIntent.OnClosePlacement -> {
                stop()
                if (_uiState.value.isReopened) forget()
            }

            is ChordStudioIntent.OnClickPaste -> paste(intent.sample)
            is ChordStudioIntent.OnClickSave -> askName(intent.sample)
            is ChordStudioIntent.OnConfirmSave -> createProject(intent.name) { startSaving(projectId = it, intent.name) }
            is ChordStudioIntent.OnClickEditNotes ->
                createProject(intent.name) { eventChannel.send(ChordStudioEvent.NavigateToMelodyEdit(it)) }
            ChordStudioIntent.OnDismissSave -> _uiState.update { it.copy(saving = null) }

            is ChordStudioIntent.OnSelectStartingPoint -> changeSamples { it.copy(startingPoint = intent.startingPoint) }
            is ChordStudioIntent.OnChooseTheme -> {
                startSong(_uiState.value.songOf(intent.theme))
                _uiState.update { it.copy(stage = Stage.LINKING, feeling = null) }
            }

            is ChordStudioIntent.OnClickOtherSong -> browseSong(intent.theme, steps = 1)
            is ChordStudioIntent.OnClickPreviousSong -> browseSong(intent.theme, steps = -1)

            is ChordStudioIntent.OnSelectFlow -> selectFlow(intent.flow)
            ChordStudioIntent.OnToggleSongOptions -> viewModelScope.launch {
                updateSongOptionsExpandedUseCase(!_uiState.value.isSongOptionsExpanded)
            }

            is ChordStudioIntent.OnSelectFeeling -> {
                changeSamples { it.copy(feeling = intent.feeling) }
                if (_uiState.value.stage == Stage.CHOOSING_TUNE) showTunes(TUNE_COUNT)
            }

            is ChordStudioIntent.OnSelectStyle -> changeSamples { it.copy(style = intent.style) }
            is ChordStudioIntent.OnSelectInstrument -> changeSound { it.copy(instrument = intent.instrument) }

            is ChordStudioIntent.OnClickSample -> playOrStop(intent.sample)

            is ChordStudioIntent.OnClickNext -> {
                val state = _uiState.value
                playOrStop(state.previewOf(intent.next) ?: return, links = state.linkToChoose..state.linkToChoose)
            }

            is ChordStudioIntent.OnClickPhrase -> {
                val state = _uiState.value
                val links = state.linkToChoose..state.linkToChoose + intent.phrase.links.lastIndex
                playOrStop(state.previewOf(intent.phrase) ?: return, links)
            }

            is ChordStudioIntent.OnClickShowChord -> {
                if (_uiState.value.sounding?.sample != intent.sample) stop()
                _uiState.update { it.copy(openedSample = intent.sample) }
            }

            ChordStudioIntent.OnDismissChord -> {
                stop()
                _uiState.update { it.copy(openedSample = null) }
            }

            is ChordStudioIntent.OnChangeStage -> changeStage(intent.stage)

            is ChordStudioIntent.OnStartLinking -> startLinking(intent.progression)
            ChordStudioIntent.OnDiscardSong -> discardSong()

            is ChordStudioIntent.OnSelectLink -> {
                changeSamples { it.copy(stage = Stage.LINKING, openedSample = null, selectedLink = intent.index) }
                playSelectedLink()
            }

            is ChordStudioIntent.OnClickLink ->
                if (_uiState.value.selectedLink != null) {
                    editLink { index -> replacing(index, intent.next.chord, intent.next.direction) to index }
                } else {
                    linkAtEnd { it + intent.next }
                }

            is ChordStudioIntent.OnSelectDirectChord ->
                if (_uiState.value.selectedLink != null) {
                    editLink { index -> replacing(index, intent.chord) to index }
                } else {
                    _uiState.update { it.copy(directChord = intent.chord) }
                    val state = _uiState.value
                    play(state.directSample ?: return, links = (state.linkToChoose..state.linkToChoose).takeIf { state.soFar != null })
                }

            is ChordStudioIntent.OnSelectDirection -> selectDirection(intent.direction)
            is ChordStudioIntent.OnSelectChoosingWay -> changeSamples { it.copy(chosenWay = intent.way) }
            is ChordStudioIntent.OnLinkPhrase -> linkAtEnd { it + intent.phrase }

            ChordStudioIntent.OnInsertLink ->
                editLink(refusal = "화음이 짧아 나눌 수 없습니다. 먼저 길이를 늘려 주세요.") { index -> inserting(index)?.let { it to index + 1 } }

            ChordStudioIntent.OnRemoveLink ->
                editLink(refusal = "화음이 하나뿐이라 뺄 수 없습니다.") { index -> removing(index)?.let { it to (index - 1).coerceAtLeast(0) } }

            is ChordStudioIntent.OnMoveLink ->
                editLink { index -> moving(index, index + intent.steps)?.let { it to index + intent.steps } }

            is ChordStudioIntent.OnLengthenLink -> {
                val keepsRest = _uiState.value.placement?.hasSoundAhead == true
                val refusal = if (intent.halves > 0) {
                    "다음 화음이 짧아 더 늘릴 수 없습니다. 다음 화음을 빼면 이 화음이 이어집니다."
                } else {
                    "마지막 화음은 더 줄일 수 없습니다. 곡이 마디 가운데에서 끝나게 됩니다."
                }
                editLink(refusal) { index -> lengthening(index, intent.halves, keepsRest)?.let { it to index } }
            }

            is ChordStudioIntent.OnSelectStart ->
                if (_uiState.value.stage == Stage.CHOOSING) {
                    changeSamples { it.copy(start = intent.start) }
                } else {
                    _uiState.value.progression?.let { changeProgression(it.startingOn(intent.start)) }
                }

            is ChordStudioIntent.OnSelectBass ->
                editLink { index -> replacing(index, chords[index].copy(bassInterval = intent.interval)) to index }

            is ChordStudioIntent.OnSelectBassMotion -> {
                val progression = _uiState.value.progression ?: return
                changeProgression(if (intent.motion == BassMotion.SMOOTH) progression.withSmoothBass else progression.withRootBass)
                playVaried()
            }

            ChordStudioIntent.OnClickUndo -> currentStep()?.let(history::undo)?.let(::restore)
            ChordStudioIntent.OnClickRedo -> currentStep()?.let(history::redo)?.let(::restore)

            is ChordStudioIntent.OnSelectTechniqueGroup -> changeSamples { it.copy(techniqueGroup = intent.group) }
            is ChordStudioIntent.OnSelectTempo -> changeVariation { it.copy(tempo = intent.tempo) }
            is ChordStudioIntent.OnSelectDynamics -> changeVariation { it.copy(dynamics = intent.dynamics) }

            is ChordStudioIntent.OnToggleTechnique ->
                changeVariation { if (intent.technique in it.techniques) it - intent.technique else it + intent.technique }

            is ChordStudioIntent.OnClickShowTechnique -> {
                if (_uiState.value.sounding?.sample != _uiState.value.varied) stop()
                _uiState.update { it.copy(openedTechnique = intent.technique) }
            }

            ChordStudioIntent.OnDismissTechnique -> _uiState.update { it.copy(openedTechnique = null) }

            ChordStudioIntent.OnClickUndoVariation ->
                song.variationHistory.undo(VariationStep(_uiState.value.chosenVariation))?.let(::restoreVariation)
            ChordStudioIntent.OnClickRedoVariation ->
                song.variationHistory.redo(VariationStep(_uiState.value.chosenVariation))?.let(::restoreVariation)

            ChordStudioIntent.OnClickMoreTunes -> showTunes(_uiState.value.tunes.size + TUNE_COUNT)
            is ChordStudioIntent.OnChooseTune -> {
                changeTune(intent.tune)
                _uiState.update { it.copy(stage = Stage.EDITING_TUNE) }
                playVaried()
            }

            is ChordStudioIntent.OnSelectRhythm -> reshapeTune { it.unbared().copy(rhythm = intent.rhythm) }
            is ChordStudioIntent.OnSelectForm -> reshapeTune { (if (it.form == intent.form) it else changeForm(it, intent.form)).unbared() }
            ChordStudioIntent.OnClickFlip -> reshapeTune { it.unbared().copy(isFlipped = !it.isFlipped) }
            is ChordStudioIntent.OnSelectOrnament -> reshapeTune { it.copy(ornament = intent.ornament) }
            is ChordStudioIntent.OnSelectContour ->
                // 같은 굴곡을 다시 누른 것이면 옮겨 둔 뼈대 음을 지킨다.
                reshapeTune { if (it.contour == intent.contour) it else redraw(it.copy(contour = intent.contour)) }

            is ChordStudioIntent.OnSelectBar -> {
                _uiState.update { it.copy(selectedBar = intent.bar) }
                playSelectedBar()
            }

            is ChordStudioIntent.OnMoveSkeleton -> moveSkeleton(intent.steps)
            ChordStudioIntent.OnRemoveTune -> {
                changeTune(null)
                changeSamples { it.copy(stage = Stage.CHOOSING_TUNE) }
            }

            ChordStudioIntent.OnClickUndoTune -> song.tuneHistory.undo(TuneStep(_uiState.value.tune))?.let(::restoreTune)
            ChordStudioIntent.OnClickRedoTune -> song.tuneHistory.redo(TuneStep(_uiState.value.tune))?.let(::restoreTune)

            is ChordStudioIntent.OnSelectSongForm -> changeSamples { it.copy(songForm = intent.form) }
            is ChordStudioIntent.OnSelectContrast -> {
                _uiState.update { it.copy(chosenContrast = intent.flow) }
                val arranged = _uiState.value.arranged ?: return
                playPart(arranged.parts.indexOfFirst { it.kind == SongPartKind.CONTRAST })
            }

            is ChordStudioIntent.OnClickPart -> if (_uiState.value.soundingPart == intent.index) stop() else playPart(intent.index)
            ChordStudioIntent.OnClickSongPlayPause -> if (_uiState.value.isSongPlaying) stop() else playSongFrom(_songPosition.value)
            is ChordStudioIntent.OnSeekSong -> {
                if (_uiState.value.isSongPlaying) {
                    isSeekingWhilePlaying = true
                    soundingFollower?.cancel()
                    melodyPlayer.pause()
                }
                _songPosition.value = intent.position
            }

            ChordStudioIntent.OnFinishSeekSong -> if (isSeekingWhilePlaying) playSongFrom(_songPosition.value)
            ChordStudioIntent.OnStop -> stop()
        }
    }

    private fun paste(sample: ChordSample) {
        val placement = _uiState.value.placement ?: return
        stop()
        _uiState.update { it.copy(openedSample = null) }
        val chords = perform(sample)
        val hasTune = chords.score.chordSections.any { it.song.tune != null }
        // 붙이는 쪽에서 거절하면 이 화면이 이미 닫힌 뒤라, 고르던 화음을 둔 채 여기서 알린다.
        if (placement.place(chords).performance.score.layers.size > MelodyScore.MAX_LAYER_COUNT) {
            val way = if (hasTune) "멜로디를 빼거나" else "화음을 줄이거나"
            val message = "레이어는 ${MelodyScore.MAX_LAYER_COUNT}개까지입니다. $way 레이어를 지워 주세요."
            eventChannel.trySend(ChordStudioEvent.ShowToast(message))
            return
        }
        if (placement.section != null) {
            forget()
        } else {
            // 다음 자리에서 열면 방금 붙인 것에 이어질 화음부터 보이고, 멜로디도 방금 붙인 것에 이어 새로 고른다.
            if (hasTune) changeTune(null)
            _uiState.update { it.copy(stage = Stage.CHOOSING, selectedLink = null) }
        }
        eventChannel.trySend(ChordStudioEvent.Paste(chords))
    }

    private fun askName(sample: ChordSample) {
        stop()
        viewModelScope.launch {
            val name = suggestMelodySongNameUseCase(title = _uiState.value.theme?.label)
            _uiState.update { it.copy(saving = ChordStudioUiState.Saving(sample, name, lengthMs = perform(sample).score.endMs)) }
        }
    }

    private fun createProject(name: String, onCreated: suspend (projectId: Int) -> Unit) {
        val sample = _uiState.value.saving?.sample ?: return
        _uiState.update { it.copy(saving = null) }
        val score = perform(sample).score
        viewModelScope.launch {
            createMelodyProjectUseCase(name, score)
                .onSuccess { onCreated(it) }
                .onFailure {
                    eventChannel.send(ChordStudioEvent.ShowToast("저장하지 못했습니다. 저장 공간을 확인하고 다시 시도해 주세요."))
                }
        }
    }

    /** 소리를 만드는 데 수십 초가 걸려 백그라운드 작업에 맡기고 화면을 닫는다. */
    private suspend fun startSaving(projectId: Int, name: String) {
        // 작업이 시작되기 전에 음악 만들기 탭에서 프로젝트를 열어 또 저장하면 곡이 둘 생긴다.
        reserveMelodySaveUseCase(projectId)
        startMelodySave.start(projectId, name)
            .onSuccess {
                notificationNotice.onResultWorkStarted()
                eventChannel.send(ChordStudioEvent.ShowToast("저장을 시작했어요. 완료되면 알려드릴게요."))
            }
            .onFailure {
                releaseMelodySaveUseCase(projectId)
                eventChannel.send(ChordStudioEvent.ShowToast("곡으로 저장하지 못했습니다. 만든 것은 음악 만들기 탭에 남아 있습니다."))
            }
        eventChannel.send(ChordStudioEvent.NavigateToBack)
    }

    private fun browseSong(theme: SongTheme, steps: Int) {
        val state = _uiState.value
        val browser = songBrowsers.getOrPut(theme) {
            theme.browse(theme.flows.map { state.songOn(theme, it) }, state.placement).iterator()
        }
        val browsed = state.browsedSongs[theme] ?: BrowsedSongs(listOf(browser.next()), index = 0)
        val index = (browsed.index + steps).coerceAtLeast(0)
        val next = when {
            index in browsed.songs.indices -> browsed.copy(index = index)
            browser.hasNext() -> BrowsedSongs(browsed.songs + browser.next(), index)
            // 다 들었으면 처음 것으로 돌아간다.
            else -> browsed.copy(index = 0)
        }
        _uiState.update { it.copy(browsedSongs = it.browsedSongs + (theme to next)) }
        play(next.current)
    }

    /** 이은 화음은 버리지 않고 새 자리의 앞 화음에 다시 잇는다. */
    private fun moveTo(placement: ChordPlacement) {
        heardSample = null
        // 붙일 자리가 바뀌면 조와 앞 화음이 달라져 바꿔 듣던 곡도 맞지 않는다.
        songBrowsers.clear()
        _uiState.update {
            it.copy(
                placement = placement,
                browsedSongs = emptyMap(),
                // 박자가 달라지면 고른 마디가 없을 수 있다.
                selectedBar = null,
                // 이미 시작한 곡에서는 새로 시작하는 것보다 이어 가는 것이 먼저다.
                startingPoint = if (placement.preceding.isEmpty()) StartingPoint.THEME else StartingPoint.CHORD,
                instrument = placement.instrument ?: it.instrument,
                progression = it.progression?.after(placement.preceding),
                // 멜로디가 있는 자리에는 새로 얹지 않고, 뒤에 다른 것이 있는 자리에서는 한 곡으로 펼치지 않는다.
                stage = when {
                    placement.hasMelody -> minOf(it.stage, Stage.VARYING)
                    placement.hasRoom -> it.stage
                    else -> minOf(it.stage, Stage.EDITING_TUNE)
                },
            )
        }
        if (_uiState.value.stage >= Stage.CHOOSING_TUNE) startTuning()
    }

    /** 붙일 때 만든 것을 그대로 펼친다. */
    private fun reopen(placement: ChordPlacement, section: ChordSection, link: Int?) {
        val (progression, variation, tune, theme) = section.song
        history = EditHistory()
        song = Song(theme)
        _uiState.update {
            ChordStudioUiState(
                placement = placement,
                stage = Stage.LINKING,
                instrument = placement.instrument ?: it.instrument,
                theme = theme,
                isSongOptionsExpanded = it.isSongOptionsExpanded,
                progression = progression,
                selectedLink = link,
                chosenVariation = variation,
                tune = tune,
            )
        }
    }

    /** 다시 연 화음의 원본은 곡에 있다. 고치던 것을 남기면 다음에 열 때 버린 것이 먼저 보인다. */
    private fun forget() {
        _uiState.update { ChordStudioUiState(isSongOptionsExpanded = it.isSongOptionsExpanded) }
    }

    private fun startSong(sample: ChordSample.Varied) {
        if (_uiState.value.varied == sample) {
            showProgression(sample.progression)
        } else {
            replaceWith(Step(sample.progression, selectedLink = null, sample.variation, sample.tune, Song(sample.theme)))
        }
    }

    private fun replaceWith(step: Step) {
        currentStep()?.let(history::record)
        restore(step)
    }

    /** 고른 흐름을 다시 누른 것이면 뒤에 더 이은 화음을 지킨다. */
    private fun selectFlow(flow: ThemeFlow) {
        val current = _uiState.value.progression ?: return
        if (flow != _uiState.value.flow) changeProgression(flow.progression.movedTo(current.tonic).after(current.preceding))
        playVaried()
    }

    private fun linkAtEnd(link: (ChordProgression) -> ChordProgression) {
        val linked = link(_uiState.value.soFar ?: return)
        if (_uiState.value.stage == Stage.CHOOSING) startLinking(linked) else changeProgression(linked)
    }

    /** 화음을 고르는 자리에서 고른 [progression] 으로 잇기 시작한다. */
    private fun startLinking(progression: ChordProgression) {
        val state = _uiState.value
        val continued = state.placement?.continuedBy(progression)
        when {
            continued != null -> startSong(continued)
            // 손에 든 것을 다시 고른 것이면 고쳐 둔 변주와 멜로디를 지킨다.
            state.theme == null && progression == state.progression -> showProgression(progression)
            // 앞에서 고른 변주와 멜로디는 그 곡의 것이라, 새로 시작하면 두고 간다.
            else -> replaceWith(Step(progression, selectedLink = null, chosenVariation = null, tune = null, Song(theme = null)))
        }
        _uiState.update { it.copy(stage = Stage.LINKING, openedSample = null) }
    }

    private fun discardSong() {
        history = EditHistory()
        song = Song(theme = null)
        changeSamples {
            it.copy(theme = null, progression = null, chosenVariation = null, tune = null, canUndo = false, canRedo = false)
        }
    }

    /** 고른 화음을 고치고 바로 들려준다. [edit] 는 고친 것과 그 뒤에 고를 자리를 내고, 고칠 수 없으면 null 을 내어 [refusal] 을 알리게 한다. */
    private fun editLink(refusal: String? = null, edit: ChordProgression.(index: Int) -> Pair<ChordProgression, Int>?) {
        val index = _uiState.value.selectedLink ?: return
        val edited = _uiState.value.progression?.edit(index)
        if (edited != null) {
            changeProgression(edited.first, selectedLink = edited.second)
            if (_uiState.value.varied != _uiState.value.sounding?.sample) playSelectedLink()
        } else if (refusal != null) {
            eventChannel.trySend(ChordStudioEvent.ShowToast(refusal))
        }
    }

    private fun selectDirection(direction: SoundDirection?) {
        val state = _uiState.value
        if (state.selectedLink == null) return changeSamples { it.copy(nextDirection = direction) }
        val varied = state.varied ?: return
        val refusal = if (direction == SoundDirection.UP) "이 화음은 더 높일 수 없습니다." else "이 화음은 더 낮출 수 없습니다."
        editLink(refusal) { index ->
            val hasRoom = direction == null || listOf(links[index]).heading(direction, varied, index, state.placement).isNotEmpty()
            if (hasRoom) replacing(index, chords[index], direction) to index else null
        }
    }

    /** [index] 번째 화음의 뒤쪽을 나눠, 거기에 권할 것 가운데 앞뒤와 다르게 들리는 첫째를 놓은 것. */
    private fun ChordProgression.inserting(index: Int): ChordProgression? {
        val split = splitting(index) ?: return null
        val (matching, others) = _uiState.value.copy(progression = split, selectedLink = index + 1).nextChords
        val inserted = (matching + others).firstBetween(split.chords[index], split.chords.getOrNull(index + 2))
        return if (inserted == null) split else split.replacing(index + 1, inserted.chord)
    }

    /** 고른 화음은 앞뒤와 이어서 들어야 어울리는지 안다. */
    private fun playSelectedLink() {
        val state = _uiState.value
        val link = state.selectedLink ?: return
        play(state.varied ?: return, links = link..link)
    }

    private fun changeProgression(changed: ChordProgression, selectedLink: Int? = null) {
        val current = currentStep()
        if (current != null && changed != current.progression) history.record(current)
        showProgression(changed, selectedLink)
    }

    private fun currentStep(): Step? =
        _uiState.value.run { progression?.let { Step(it, selectedLink, chosenVariation, tune, song) } }

    /** 이은 것만 되돌릴 때는 지금 변주와 멜로디를 남기고, 통째로 갈아 끼운 것을 넘나들 때만 그것도 그때 것으로 바꾼다. */
    private fun restore(step: Step) {
        if (step.song !== song) {
            song = step.song
            _uiState.update { it.copy(theme = song.theme) }
            showVariation(step.chosenVariation)
            showTune(step.tune)
        }
        // 다른 자리에서 이은 것일 수 있다.
        showProgression(step.progression.after(_uiState.value.placement?.preceding.orEmpty()), step.selectedLink)
    }

    private fun showProgression(progression: ChordProgression, selectedLink: Int? = null) {
        val heard = when (val sample = _uiState.value.sounding?.sample) {
            is ChordSample.Linked -> sample.progression
            is ChordSample.Varied -> sample.progression
            else -> null
        }
        // 들어 보던 추천을 이으면 울리던 것이 그대로 이은 화음이라 끊지 않는다.
        if (heard != progression) stop()
        _uiState.update {
            it.copy(
                progression = progression,
                selectedLink = selectedLink,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
            )
        }
    }

    private fun changeVariation(change: (ChordVariation) -> ChordVariation) {
        val state = _uiState.value
        val changed = change(state.variation)
        if (changed != state.variation) song.variationHistory.record(VariationStep(state.chosenVariation))
        showVariation(changed)
        playVaried()
    }

    private fun showVariation(variation: ChordVariation?) = _uiState.update {
        it.copy(
            chosenVariation = variation,
            openedTechnique = null,
            canUndoVariation = song.variationHistory.canUndo,
            canRedoVariation = song.variationHistory.canRedo,
        )
    }

    private fun restoreVariation(step: VariationStep) {
        showVariation(step.variation)
        playVaried()
    }

    /** 바꾼 것이 귀로만 드러나므로 바로 들려준다. 들어 보던 것을 골랐으면 그대로 두어 끊지 않는다. */
    private fun playVaried() {
        val varied = _uiState.value.varied
        if (varied != null && varied != _uiState.value.sounding?.sample) play(varied)
    }

    private fun changeStage(stage: Stage) {
        if (!_uiState.value.canGoTo(stage)) {
            val message = if (_uiState.value.tune == null) {
                "멜로디를 얹은 뒤에 한 곡으로 펼칠 수 있습니다."
            } else {
                "뒤에 다른 화음이나 멜로디가 있어 펼치면 겹칩니다. 곡의 맨 뒤에서 펼쳐 주세요."
            }
            eventChannel.trySend(ChordStudioEvent.ShowToast(message))
            return
        }
        val isStartingTuning = !_uiState.value.stage.isTuning && stage.isTuning
        changeSamples {
            // 뒤로 가기를 빠르게 두 번 누르면 이미 나온 자리로 또 나온다.
            val leftStage = if (it.stage == Stage.CHOOSING) it.leftStage else it.stage
            it.copy(stage = stage, leftStage = leftStage, selectedLink = null, selectedBar = null)
        }
        if (isStartingTuning) startTuning()
    }

    /** 화음이나 붙일 자리가 그새 바뀌었으면 마디 수도, 권할 멜로디도 달라진다. */
    private fun startTuning() = showTunes(TUNE_COUNT)

    private fun showTunes(count: Int) {
        val state = _uiState.value
        val sample = state.varied ?: return
        // 하나 더 받아 봐야 더 볼 것이 남았는지 안다.
        val tunes = recommendTunes(sample, state.placement, state.feelingSoFar, count + 1)
        _uiState.update { it.copy(tunes = tunes.take(count), hasMoreTunes = tunes.size > count) }
    }

    private fun changeTune(changed: Tune?) {
        val current = _uiState.value.tune
        if (changed != current) song.tuneHistory.record(TuneStep(current))
        showTune(changed)
    }

    private fun showTune(tune: Tune?) = _uiState.update {
        it.copy(tune = tune, canUndoTune = song.tuneHistory.canUndo, canRedoTune = song.tuneHistory.canRedo)
    }

    private fun restoreTune(step: TuneStep) {
        showTune(step.tune)
        changeSamples { it.copy(stage = if (step.tune == null) Stage.CHOOSING_TUNE else Stage.EDITING_TUNE) }
    }

    private fun reshapeTune(change: (Tune) -> Tune) {
        changeTune(change(_uiState.value.tune ?: return))
        playVaried()
    }

    /** 뼈대만 부르는 동안에는 리듬이나 짜임을 바꿔도 들리지 않으므로 사이의 음을 되살린다. */
    private fun Tune.unbared(): Tune = if (ornament == TuneOrnament.SKELETON_ONLY) copy(ornament = TuneOrnament.NORMAL) else this

    private fun redraw(tune: Tune): Tune {
        val state = _uiState.value
        return redrawTune(state.varied ?: return tune, state.placement, tune)
    }

    private fun changeForm(tune: Tune, form: TuneForm): Tune {
        val state = _uiState.value
        return state.varied?.changingForm(state.sung ?: return tune, form) ?: tune
    }

    private fun moveSkeleton(steps: Int) {
        val state = _uiState.value
        val sung = state.sung ?: return
        changeTune(state.varied?.movingSkeleton(sung, state.selectedBar ?: return, steps) ?: return)
        playSelectedBar()
    }

    /** 옮긴 음이 다음 마디로 이어지는 데까지 들어야 어울리는지 안다. */
    private fun playSelectedBar() {
        val state = _uiState.value
        val bar = state.selectedBar ?: return
        val lastBar = state.sung?.skeleton?.lastIndex ?: return
        play(state.varied ?: return, bars = bar..minOf(bar + 1, lastBar))
    }

    private fun playPart(index: Int) {
        play((_uiState.value.arranged ?: return).copy(from = index))
    }

    private fun playSongFrom(position: Duration) {
        val state = _uiState.value
        // 끝까지 끌어 놓고 누르면 처음부터 듣는 것으로 본다.
        play(state.arranged ?: return, songPosition = position.takeIf { it < state.songLength } ?: Duration.ZERO)
    }

    private fun changeSamples(change: (ChordStudioUiState) -> ChordStudioUiState) {
        stop()
        _songPosition.value = Duration.ZERO
        heardSample = null
        _uiState.update(change)
    }

    /** 바꾼 것이 귀로만 드러나므로 바로 들려준다. */
    private fun changeSound(change: (ChordStudioUiState) -> ChordStudioUiState) {
        _uiState.update(change)
        val sample = heardSample ?: _uiState.value.firstSample
        if (sample != null) play(sample)
    }

    private fun playOrStop(sample: ChordSample, links: IntRange? = null) {
        if (_uiState.value.sounding?.sample == sample) stop() else play(sample, links = links)
    }

    /**
     * [bars] 는 얹은 멜로디의 몇째 마디만, [links] 는 몇째 화음만 앞뒤와 이어서 들려줄지다. [songPosition] 은 펼친 곡을 듣던 자리에서
     * 이을 때 그 자리다.
     */
    private fun play(sample: ChordSample, bars: IntRange? = null, links: IntRange? = null, songPosition: Duration? = null) {
        stop()
        if (playbackController.isPlaying) playbackController.pause()
        // 뒤쪽만 들려줄 때도 처음부터 친 것의 그 자리부터 튼다. 곡에 붙인 뒤와 같은 멜로디가 함께 울려야 한다.
        val (whole, from) = when (sample) {
            is ChordSample.Linked -> sample.copy(from = 0) to sample.from
            is ChordSample.Arranged -> sample.copy(from = 0) to sample.from
            is ChordSample.Single, is ChordSample.Connected, is ChordSample.Varied -> sample to 0
        }
        // 듣던 곡을 잇거나 넘겨 듣는 것이면 우연으로 정한 음도 듣던 그대로여야 한다.
        if (songPosition == null) heardSeeds[whole] = Random.nextInt()
        val chords = perform(whole)
        val state = _uiState.value
        val placement = state.placement
        val placed = placement?.place(chords)
        val performance = placed?.performance ?: chords
        val score = if (placement == null) performance.score else performance.score.audibleWhereDiffersFrom(placement.score)
        val offset = performance.cues.first().startTick - chords.cues.first().startTick
        val skeleton = (sample as? ChordSample.Varied)?.let { singTune(it, placement) }?.skeleton.orEmpty()
        // 고르고 잇는 동안에는 만들던 곡의 앞 화음에서 넘어오는 것까지 들려야 한다.
        val hasLeadIn = (links?.first ?: from) == 0 && when (sample) {
            is ChordSample.Linked -> sample.progression.preceding.isNotEmpty()
            is ChordSample.Varied -> state.stage <= Stage.LINKING && sample.progression.preceding.isNotEmpty()
            is ChordSample.Single, is ChordSample.Connected, is ChordSample.Arranged -> false
        }
        val firstTick = when {
            links != null -> performance.startTickInto(links.first)
            // 앞에 긴 화음이 있으면 몇째 화음인지와 몇째로 치는지가 다르다.
            from > 0 -> performance.cues.first { it.chordIndex == from }.startTick
            else -> performance.cues.first().startTick
        }
        // 앞 화음에 이어 붙인 뒤에 곡의 맨 앞으로 옮겨 놓았을 수 있다.
        val leadInTick = (firstTick - if (hasLeadIn) score.ticksPerBar else 0).coerceAtLeast(0)
        val startTick = bars?.let { offset + skeleton[it.first].startTick } ?: leadInTick
        val endTick = bars?.let { offset + skeleton[it.last].endTick }
            ?: links?.let { performance.endTickOutOf(it.last) }
            ?: placed?.endTick
        val songStartMs = score.msOf(performance.cues.first().startTick)
        val startAtMs = if (songPosition == null) score.msOf(startTick) else songStartMs + songPosition.inWholeMilliseconds
        val endAtMs = endTick?.let(score::msOf) ?: Long.MAX_VALUE
        melodyPlayer.play(endTick?.let { score.withoutNotesFrom(it) } ?: score, startAtMs, pcmOf)
        heardSample = sample
        soundingFollower = viewModelScope.launch {
            var positionMs = startAtMs
            while (melodyPlayer.isPlaying && positionMs < endAtMs) {
                val sounding = ChordStudioUiState.Sounding(
                    sample = sample,
                    index = performance.chordIndexAt(positionMs)?.let { it - from },
                    // 마디가 시작하는 시각은 밀리초 아래를 버린 값이라, 그만큼 더하지 않으면 앞 마디로 읽힌다.
                    bar = skeleton.indexOfLast { offset + it.startTick <= score.tickAt(positionMs + 1) }.takeIf { it >= 0 },
                )
                // 상태를 새로 만들 때마다 추천을 다시 계산하므로 울리는 화음이 바뀔 때만 만든다.
                if (_uiState.value.sounding != sounding) _uiState.update { it.copy(sounding = sounding) }
                if (sample is ChordSample.Arranged) _songPosition.value = (positionMs - songStartMs).milliseconds
                delay(minOf(POSITION_POLLING_INTERVAL, (endAtMs - positionMs).milliseconds))
                positionMs = melodyPlayer.currentPositionMs ?: positionMs
            }
            melodyPlayer.pause()
            _uiState.update { it.copy(sounding = null) }
            if (sample is ChordSample.Arranged) _songPosition.value = Duration.ZERO
        }
    }

    private fun perform(sample: ChordSample): ChordPerformance {
        val state = _uiState.value
        val random = Random(heardSeeds.getOrPut(sample) { Random.nextInt() })
        return performChords(sample, ChordPattern.BLOCK, state.instrument, random, state.placement)
    }

    /** 소리를 꺼 둔 레이어에 놓이는 화음도 고르는 동안에는 들려야 한다. */
    private fun MelodyScore.audibleWhereDiffersFrom(song: MelodyScore) = copy(
        layers = layers.mapIndexed { index, layer ->
            when {
                layer !is MelodyNoteLayer || layer == song.layers.getOrNull(index) -> layer
                else -> layer.copy(isMuted = false, volume = if (layer.volume > 0f) layer.volume else 1f)
            }
        },
    )

    private fun stop() {
        soundingFollower?.cancel()
        isSeekingWhilePlaying = false
        melodyPlayer.pause()
        _uiState.update { it.copy(sounding = null) }
    }

    override fun onCleared() {
        melodyPlayer.release()
        super.onCleared()
    }

    private class Song(val theme: SongTheme?) {
        /** 통째로 갈아 끼운 것은 화음을 되돌릴 때 함께 돌아오므로, 변주나 멜로디만 되돌릴 자리에는 남기지 않는다. */
        val variationHistory = EditHistory<VariationStep>()
        val tuneHistory = EditHistory<TuneStep>()
    }

    private class Step(
        val progression: ChordProgression,
        val selectedLink: Int?,
        val chosenVariation: ChordVariation?,
        val tune: Tune?,
        val song: Song,
    )

    /** 아직 고르지 않은 것도 되돌릴 자리다. */
    private class VariationStep(val variation: ChordVariation?)

    /** 아직 얹지 않은 것도 되돌릴 자리다. */
    private class TuneStep(val tune: Tune?)

    private companion object {
        /** 한 번에 권하는 멜로디 수. */
        const val TUNE_COUNT = 6
        val POSITION_POLLING_INTERVAL = 100.milliseconds
    }
}
