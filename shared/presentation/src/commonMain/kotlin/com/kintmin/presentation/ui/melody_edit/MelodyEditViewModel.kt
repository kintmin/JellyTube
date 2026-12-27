package com.kintmin.presentation.ui.melody_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_edit.model.AudioEditTimeline
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.domain.chord_studio.rule.chordPlacementAt
import com.kintmin.domain.chord_studio.rule.place
import com.kintmin.domain.chord_studio.rule.reopening
import com.kintmin.domain.chord_studio.rule.trackingChordsFrom
import com.kintmin.domain.chord_studio.rule.variationsOf
import com.kintmin.domain.chord_studio.rule.withoutLayer
import com.kintmin.domain.melody_studio.model.MelodyAudioLayer
import com.kintmin.domain.melody_studio.model.MelodyLayer
import com.kintmin.domain.melody_studio.model.MelodyMaterial
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.port.MelodyPcm
import com.kintmin.domain.melody_studio.usecase.CreateMelodyAudioLayerUseCase
import com.kintmin.domain.melody_studio.usecase.DeleteUnusedMelodyMaterialsUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchSavingMelodyProjectIdsFlowUseCase
import com.kintmin.domain.melody_studio.usecase.ReleaseMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.ReserveMelodySaveUseCase
import com.kintmin.domain.melody_studio.usecase.UpdateMelodyScoreUseCase
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.mvi.EditHistory
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.background_work.StartMelodySave
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.melody_edit.material.MelodyMaterialLoader
import com.kintmin.presentation.ui.melody_edit.navigation.MelodyEditScreenRoute
import com.kintmin.presentation.ui.melody_edit.view.melodyRollRows
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

class MelodyEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val fetchMelodyProjectFlowUseCase: FetchMelodyProjectFlowUseCase,
    private val fetchSavingMelodyProjectIdsFlowUseCase: FetchSavingMelodyProjectIdsFlowUseCase,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    private val materialLoader: MelodyMaterialLoader,
    private val createMelodyAudioLayerUseCase: CreateMelodyAudioLayerUseCase,
    private val deleteUnusedMelodyMaterialsUseCase: DeleteUnusedMelodyMaterialsUseCase,
    private val updateMelodyScoreUseCase: UpdateMelodyScoreUseCase,
    private val reserveMelodySaveUseCase: ReserveMelodySaveUseCase,
    private val releaseMelodySaveUseCase: ReleaseMelodySaveUseCase,
    private val startMelodySave: StartMelodySave,
    private val melodyPlayer: MelodyPlayer,
    private val playbackController: PlaybackController,
    private val notificationNotice: NotificationNotice,
    /** 화면을 나가면서 시작한 자동 저장이 화면과 함께 취소되면 마지막 음표를 잃는다. */
    private val autoSaveScope: CoroutineScope,
) : ViewModel() {

    private val projectId = savedStateHandle.toRoute<MelodyEditScreenRoute>().projectId

    private val _uiState = MutableStateFlow(MelodyEditUiState())
    val uiState: StateFlow<MelodyEditUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<MelodyEditEvent>(Channel.BUFFERED)
    val eventFlow: Flow<MelodyEditEvent> = eventChannel.receiveAsFlow()

    private val history = EditHistory<MelodyScore>()

    /** 저장을 맡긴 마지막 악보. 실패하면 비워 다음 기회에 다시 저장한다. */
    private var storedScore: MelodyScore? = null
    private var autoSaveTimer: Job? = null

    /** 끌기 시작할 때의 악보와 잡은 음표들. 손가락이 움직인 거리를 여기에 더해야 끄는 동안 반올림이 쌓이지 않는다. */
    private var grabbedNotes: Pair<MelodyScore, Map<Int, MelodyNote>>? = null

    /** 잡은 조각이 있는 레이어의 순번과 잡기 전의 배치. */
    private var grabbedTimeline: Pair<Int, AudioEditTimeline>? = null

    /** 끄는 동안 다른 손가락으로 지우거나 되돌려 순번이 밀렸다. 손을 뗄 때까지 끌기를 받지 않는다. */
    private var isGrabLost = false

    /** 지금 이어지는 소리를 낸 것. 건반과 음표는 두 손으로 함께 누를 수 있어, 낸 쪽을 떼었을 때만 놓는다. */
    private var soundHolder: SoundHolder? = null

    /** 재생하다가 듣는 자리를 끄는 중. 손을 떼면 그 자리부터 이어 튼다. */
    private var isSeekingWhilePlaying = false
    private var autoSave: Job? = null

    /** 바꿔 들려주는 것이 고른 자리의 끝에 닿으면 멈춘다. */
    private var variationFollower: Job? = null

    /** 먼저 맡긴 옛 악보가 나중에 써지지 않게 한다. */
    private val autoSaveMutex = Mutex()

    /** 곡이나 파일을 고르고 돌아오면 이 레이어의 음원을 바꾼다. null 이면 새 레이어를 만든다. */
    private var replacedLayerIndex: Int? = null

    init {
        viewModelScope.launch { observeProject() }
        viewModelScope.launch {
            // 레이어를 지워도 놓지 않는다. 실행 취소하면 다시 풀지 않고 이어 쓴다.
            _uiState.map { it.score.materials }.distinctUntilChanged().collect { materialLoader.load(viewModelScope, it) }
        }
        viewModelScope.launch { materialLoader.states.collect { materials -> _uiState.update { it.copy(materials = materials) } } }
        viewModelScope.launch { observeEditedAudio() }
        viewModelScope.launch {
            fetchSavingMelodyProjectIdsFlowUseCase().collect { ids -> _uiState.update { it.copy(isSaving = projectId in ids) } }
        }
        viewModelScope.launch { pollPosition() }
    }

    private val intents = Channel<MelodyEditIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: MelodyEditIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: MelodyEditIntent) {
        when (intent) {
            MelodyEditIntent.OnClickPlayPause -> togglePlayback()
            is MelodyEditIntent.OnSeek -> seek(intent.positionMs)
            MelodyEditIntent.OnSeekEnded -> endSeek()
            is MelodyEditIntent.OnChangeTempo ->
                edit { it.copy(score = it.score.copy(bpm = intent.bpm, beatsPerBar = intent.beatsPerBar)) }

            is MelodyEditIntent.OnAddLayer -> edit {
                if (!it.canAddLayer) return@edit it
                it.copy(
                    score = it.score.copy(layers = it.score.layers + MelodyNoteLayer(intent.instrument)),
                    openedLayerIndex = it.score.layers.size,
                    selectedNoteIndices = emptySet(),
                )
            }

            is MelodyEditIntent.OnClickAppSong -> {
                replacedLayerIndex = intent.replacedLayerIndex
                _uiState.update { it.copy(isSongPickerShown = true) }
            }

            is MelodyEditIntent.OnClickAudioFile -> {
                replacedLayerIndex = intent.replacedLayerIndex
                eventChannel.trySend(MelodyEditEvent.LaunchAudioFilePicker)
            }

            MelodyEditIntent.OnDismissSongPicker -> _uiState.update { it.copy(isSongPickerShown = false) }

            is MelodyEditIntent.OnSelectSong -> {
                _uiState.update { it.copy(isSongPickerShown = false) }
                placeAudio(listOf(intent.audioMediaId), createMelodyAudioLayerUseCase::fromSong)
            }

            is MelodyEditIntent.OnPickAudioFiles -> placeAudio(intent.contentUris, createMelodyAudioLayerUseCase::fromFile)

            is MelodyEditIntent.OnToggleMute -> edit {
                it.withLayer(intent.index) { layer -> layer.with(isMuted = !layer.isMuted) }
            }

            is MelodyEditIntent.OnChangeVolume -> edit(isGesture = true) {
                it.withLayer(intent.index) { layer -> layer.with(volume = intent.volume) }
            }

            is MelodyEditIntent.OnDeleteLayer -> {
                loseGrab()
                edit {
                    it.copy(
                        score = it.score.withoutLayer(intent.index),
                        selectedAudioLayerIndex = null,
                        selectedClipIndex = null,
                    )
                }
            }

            is MelodyEditIntent.OnOpenLayer -> _uiState.update {
                val isAudio = it.score.layers.getOrNull(intent.index) is MelodyAudioLayer
                it.copy(
                    openedLayerIndex = intent.index.takeUnless { isAudio },
                    selectedNoteIndices = emptySet(),
                    selectedAudioLayerIndex = intent.index.takeIf { isAudio },
                    selectedClipIndex = null,
                )
            }

            MelodyEditIntent.OnCloseLayer -> _uiState.update { it.copy(openedLayerIndex = null, selectedNoteIndices = emptySet()) }

            is MelodyEditIntent.OnSelectGrid -> _uiState.update { it.copy(grid = intent.grid, newNoteLengthTick = intent.grid.tick) }
            is MelodyEditIntent.OnPressKey -> holdNote(SoundHolder.Key, intent.midi.toDouble())
            MelodyEditIntent.OnReleaseKey -> releaseNote(SoundHolder.Key)
            is MelodyEditIntent.OnPressNote -> pressNote(intent.index)
            MelodyEditIntent.OnReleaseNote -> releaseNote(SoundHolder.Note)
            is MelodyEditIntent.OnTapNote -> tapNote(intent.index)
            is MelodyEditIntent.OnTapEmpty -> tapEmpty(intent.tick, intent.midi)
            is MelodyEditIntent.OnDragNote -> dragNote(intent)

            is MelodyEditIntent.OnDragNoteEnd -> dragNoteEnd(intent)

            MelodyEditIntent.OnGrabEnded -> {
                dropCoveredNotes()
                grabbedNotes = null
                grabbedTimeline = null
                isGrabLost = false
                history.endGesture()
            }

            is MelodyEditIntent.OnDragSelectionBox -> _uiState.update {
                val layer = it.openedLayer ?: return@update it
                it.copy(
                    selectionBox = intent.box,
                    selectedNoteIndices = layer.notes.indicesIn(intent.box, melodyRollRows(layer.instrument)),
                )
            }

            MelodyEditIntent.OnSelectionBoxEnded -> _uiState.update { it.copy(selectionBox = null) }

            MelodyEditIntent.OnClickDeleteNotes -> deleteNotes(_uiState.value.selectedNoteIndices)
            MelodyEditIntent.OnClickDuplicateNotes -> duplicateNotes()
            MelodyEditIntent.OnAddedNotesShown -> _uiState.update { it.copy(addedTicks = null) }

            MelodyEditIntent.OnClickVaryNotes -> {
                releaseAll()
                val state = _uiState.value
                startVarying(state.openedLayerIndex ?: return, state.selectedNoteIndices, fromTick = 0)
            }

            is MelodyEditIntent.OnClickVaryLayer -> {
                releaseAll()
                val state = _uiState.value
                val notes = (state.score.layers.getOrNull(intent.index) as? MelodyNoteLayer)?.notes ?: return
                // 긴 레이어를 처음부터 들으면 바꾸려던 데까지 한참 기다린다.
                startVarying(intent.index, notes.indices.toSet(), fromTick = state.score.tickAt(state.positionMs))
            }

            is MelodyEditIntent.OnClickVariation ->
                if (_uiState.value.varying?.sounding == intent.variation) stopVariation() else playVariation(intent.variation)

            is MelodyEditIntent.OnChooseVariation -> chooseVariation(intent.variation)
            MelodyEditIntent.OnDismissVariations -> {
                stopVariation()
                _uiState.update { it.copy(varying = null) }
            }

            MelodyEditIntent.OnClickAddChords -> openChords()
            is MelodyEditIntent.OnClickChord -> reopenChords(intent.sectionIndex, intent.link)
            is MelodyEditIntent.OnPasteChords -> pasteChords(intent.chords)
            MelodyEditIntent.OnDismissChords -> _uiState.update { it.copy(chordPlacement = null) }

            is MelodyEditIntent.OnSelectClip ->
                _uiState.update { it.copy(selectedAudioLayerIndex = intent.layerIndex, selectedClipIndex = intent.index) }

            is MelodyEditIntent.OnGrabClip -> {
                grabbedTimeline = (_uiState.value.score.layers.getOrNull(intent.layerIndex) as? MelodyAudioLayer)
                    ?.let { intent.layerIndex to it.timeline }
                _uiState.update { it.copy(selectedAudioLayerIndex = intent.layerIndex, selectedClipIndex = intent.index) }
            }

            MelodyEditIntent.OnCancelClipGrab -> {
                val (layerIndex, timeline) = grabbedTimeline ?: return
                editTimeline(layerIndex, isGesture = true) { timeline }
            }

            MelodyEditIntent.OnClearAudioSelection ->
                _uiState.update { it.copy(selectedAudioLayerIndex = null, selectedClipIndex = null) }

            is MelodyEditIntent.OnDragClipEdge -> dragClip(intent.layerIndex) { it.resizeEdge(intent.index, intent.edge, intent.ms) }
            is MelodyEditIntent.OnDragClip -> dragClip(intent.layerIndex) { it.move(intent.index, intent.positionMs) }

            MelodyEditIntent.OnClickSplitOrMerge -> {
                val layerIndex = _uiState.value.selectedAudioLayerIndex ?: return
                val positionMs = _uiState.value.positionMs
                loseGrab()
                editTimeline(layerIndex) { if (it.canMerge(positionMs)) it.merge(positionMs) else it.split(positionMs) }
                // 조각의 순번이 밀려 이전 선택이 다른 조각을 가리킬 수 있다.
                _uiState.update { it.copy(selectedClipIndex = null) }
            }

            MelodyEditIntent.OnClickDeleteClip -> {
                val layerIndex = _uiState.value.selectedAudioLayerIndex ?: return
                val index = _uiState.value.selectedClipIndex ?: return
                loseGrab()
                editTimeline(layerIndex) { it.delete(index) }
                _uiState.update { it.copy(selectedClipIndex = null) }
            }

            MelodyEditIntent.OnClickFitToSource -> {
                val index = _uiState.value.selectedAudioLayerIndex ?: return
                val durationMs = _uiState.value.selectedAudioLayer?.let { _uiState.value.materials[it.material]?.durationMs } ?: return
                loseGrab()
                edit { it.withLayer(index) { layer -> (layer as MelodyAudioLayer).fittedTo(durationMs) } }
                _uiState.update { it.copy(selectedClipIndex = null) }
            }

            MelodyEditIntent.OnClickBlockedSave -> _uiState.value.saveBlocker?.let {
                eventChannel.trySend(MelodyEditEvent.ShowToast("${it.message}.\n그 레이어를 고치거나 지우면 저장할 수 있습니다."))
            }

            MelodyEditIntent.OnClickUndo -> history.undo(_uiState.value.score)?.let(::restore)
            MelodyEditIntent.OnClickRedo -> history.redo(_uiState.value.score)?.let(::restore)

            MelodyEditIntent.OnStop -> {
                if (_uiState.value.isPlaying) pause()
                stopVariation()
                soundHolder?.let(::releaseNote)
                store()
            }

            is MelodyEditIntent.OnConfirmSave -> saveAsSong(intent.newMediaName)
        }
    }

    private suspend fun observeProject() {
        fetchMelodyProjectFlowUseCase(projectId).collect { project ->
            if (project == null) {
                if (_uiState.value.isLoading) eventChannel.send(MelodyEditEvent.ShowToast("프로젝트를 열지 못했습니다."))
                eventChannel.send(MelodyEditEvent.NavigateToBack)
                return@collect
            }
            _uiState.update { it.copy(name = project.name, hasOriginalSong = project.audioMediaId != null) }
            if (_uiState.value.isLoading) open(project)
        }
    }

    private fun open(project: MelodyProject) {
        storedScore = project.score
        _uiState.update { it.copy(isLoading = false, score = project.score) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun observeEditedAudio() {
        fetchMelodyProjectFlowUseCase(projectId)
            .map { it?.audioMediaId }
            .distinctUntilChanged()
            .flatMapLatest { audioMediaId ->
                if (audioMediaId == null) return@flatMapLatest flowOf(false)
                fetchAudioMediaDetailFlowUseCase(audioMediaId)
                    .map { linked ->
                        val audioMedia = linked.firstOrNull()?.audioMedia
                        // 임시 저장은 시각만 남기고, 시각을 남기기 전에 만든 편집본은 파일만 있다
                        audioMedia?.audioEditedTime != null || audioMedia?.editedAudioFileFullPath != null
                    }
            }
            .collect { hasAudioEdit -> _uiState.update { it.copy(hasAudioEdit = hasAudioEdit) } }
    }

    /** 고른 음원마다 레이어를 하나씩 만든다. [replacedLayerIndex] 가 있으면 첫 음원을 그 레이어에 잇고 배치는 남긴다. */
    private fun <T> placeAudio(picked: List<T>, create: suspend (T) -> Result<MelodyAudioLayer>) {
        if (_uiState.value.isAddingAudio || picked.isEmpty()) return
        val replacedIndex = replacedLayerIndex
        val replaced = replacedIndex?.let(_uiState.value.score.layers::getOrNull) as? MelodyAudioLayer
        replacedLayerIndex = null
        _uiState.update { it.copy(isAddingAudio = true) }
        viewModelScope.launch {
            for (item in if (replaced != null) picked.take(1) else picked) {
                if (replaced == null && !_uiState.value.canAddLayer) {
                    showLayerLimit()
                    break
                }
                create(item)
                    .onSuccess { layer ->
                        materialLoader.reopenIfDisconnected(viewModelScope, layer.material)
                        if (replaced != null) reconnect(replacedIndex, replaced, layer) else addAudioLayer(layer)
                    }
                    .onFailure { eventChannel.send(MelodyEditEvent.ShowToast("음원을 가져오지 못했습니다.")) }
            }
            _uiState.update { it.copy(isAddingAudio = false) }
        }
    }

    private fun showLayerLimit() {
        eventChannel.trySend(MelodyEditEvent.ShowToast("레이어는 ${MelodyScore.MAX_LAYER_COUNT}개까지라 나머지는 넣지 않았습니다."))
    }

    private fun addAudioLayer(layer: MelodyAudioLayer) {
        // 음원을 복사하는 사이 다시 실행으로 레이어가 늘었을 수 있다.
        if (!_uiState.value.canAddLayer) return showLayerLimit()
        edit { it.copy(score = it.score.copy(layers = it.score.layers + layer)) }
    }

    private fun reconnect(index: Int, replaced: MelodyAudioLayer, picked: MelodyAudioLayer) {
        fun MelodyLayer?.isReplaced() = this is MelodyAudioLayer && material == replaced.material
        // 음원을 복사하는 사이 레이어가 지워지거나 밀렸을 수 있다.
        val layers = _uiState.value.score.layers
        val target = if (layers.getOrNull(index).isReplaced()) index else layers.indexOfFirst { it.isReplaced() }
        if (target < 0) {
            eventChannel.trySend(MelodyEditEvent.ShowToast("음원을 바꿀 레이어가 없어졌습니다."))
            return
        }
        edit { state ->
            state.withLayer(target) { layer ->
                (layer as MelodyAudioLayer).copy(material = picked.material).fittedTo(picked.timeline.originDurationMs)
            }
        }
    }

    private fun dragClip(layerIndex: Int, transform: (AudioEditTimeline) -> AudioEditTimeline) {
        if (isGrabLost) return
        editTimeline(layerIndex, isGesture = true, transform)
    }

    private fun editTimeline(layerIndex: Int, isGesture: Boolean = false, transform: (AudioEditTimeline) -> AudioEditTimeline) {
        edit(isGesture) { state ->
            state.withLayer(layerIndex) { layer ->
                if (layer !is MelodyAudioLayer) return@withLayer layer
                // 원본이 길어졌으면 늘어난 뒤쪽도 끌어낼 수 있게 한다.
                val durationMs = state.materials[layer.material]?.durationMs ?: 0
                val timeline = if (durationMs > layer.timeline.originDurationMs) layer.timeline.clampTo(durationMs) else layer.timeline
                layer.arranged(transform(timeline))
            }
        }
    }

    private fun MelodyEditUiState.withLayer(index: Int, transform: (MelodyLayer) -> MelodyLayer) = copy(
        score = score.copy(layers = score.layers.mapIndexed { i, layer -> if (i == index) transform(layer) else layer }),
    )

    private fun MelodyLayer.with(volume: Float = this.volume, isMuted: Boolean = this.isMuted): MelodyLayer = when (this) {
        is MelodyNoteLayer -> copy(volume = volume, isMuted = isMuted)
        is MelodyAudioLayer -> copy(volume = volume, isMuted = isMuted)
    }

    /** 드럼은 누르면 지우므로 소리를 내지 않는다. */
    private fun pressNote(index: Int) {
        val layer = _uiState.value.openedLayer ?: return
        val note = layer.notes.getOrNull(index) ?: return
        if (!layer.instrument.isDrums) holdNote(SoundHolder.Note, note.pitch)
    }

    private fun tapNote(index: Int) {
        val layer = _uiState.value.openedLayer ?: return
        if (index !in layer.notes.indices) return
        if (!layer.instrument.isDrums) {
            touchNote(index)
        } else if (!clearSelection()) {
            deleteNotes(setOf(index))
        }
    }

    private fun tapEmpty(tick: Int, midi: Int) {
        val state = _uiState.value
        // 고른 것을 풀려고 누른 자리에 음표가 생기면 안 된다. 하나만 골라진 것은 방금 찍은 음표라 이어서 찍는다.
        val isSelecting = state.selectedNoteIndices.size > 1 || state.openedLayer?.instrument?.isDrums == true
        if (isSelecting && clearSelection()) return
        insertNote(tick, midi)
    }

    private fun clearSelection(): Boolean {
        if (_uiState.value.selectedNoteIndices.isEmpty()) return false
        _uiState.update { it.copy(selectedNoteIndices = emptySet()) }
        return true
    }

    /** 드럼은 소리의 길이가 정해져 있고 누르면 지우므로 고르지도 길이를 따라가지도 않는다. */
    private fun touchNote(index: Int) = _uiState.update {
        val layer = it.openedLayer ?: return@update it
        val note = layer.notes.getOrNull(index) ?: return@update it
        if (layer.instrument.isDrums) {
            it.copy(selectedNoteIndices = emptySet())
        } else {
            it.copy(selectedNoteIndices = setOf(index), newNoteLengthTick = note.lengthTick)
        }
    }

    private fun insertNote(tick: Int, midi: Int) {
        val isInserted = editLayer { layer, state ->
            val grid = state.grid.tick
            val length = if (layer.instrument.isDrums) grid else state.newNoteLengthTick
            val cell = state.score.gridCellAt(tick, grid)
            // 더 잘게 찍은 음표가 같은 칸에 있으면 겹치지 않게 그 사이만 채운다
            val sameKey = layer.notes.filter { it.midi == midi }
            if (sameKey.any { tick in it.startTick until it.endTick }) return@editLayer state to layer
            val startTick = maxOf(cell.first, sameKey.filter { it.endTick <= tick }.maxOfOrNull { it.endTick } ?: 0)
            val endTick = minOf(
                if (length > grid) cell.first + length else cell.last + 1,
                startTick + length,
                sameKey.filter { it.startTick > tick }.minOfOrNull { it.startTick } ?: Int.MAX_VALUE,
            )
            val note = MelodyNote(startTick = startTick, lengthTick = endTick - startTick, midi = midi)
            state.copy(selectedNoteIndices = if (layer.instrument.isDrums) emptySet() else setOf(layer.notes.size)) to
                layer.copy(notes = layer.notes + note)
        }
        if (isInserted) strikeNote(midi.toDouble())
    }

    /** 고른 음표를 잡으면 고른 것을 모두, 아니면 그 음표만 잡는다. */
    private fun grab(index: Int): Pair<MelodyScore, Map<Int, MelodyNote>>? {
        if (isGrabLost) return null
        grabbedNotes?.let { return it }
        val notes = _uiState.value.openedLayer?.notes ?: return null
        if (index !in notes.indices) return null
        val state = _uiState.value
        if (index !in state.selectedNoteIndices || index == state.resizableNoteIndex) touchNote(index)
        val indices = _uiState.value.selectedNoteIndices.ifEmpty { setOf(index) }
        return (state.score to indices.associateWith { notes[it] }).also { grabbedNotes = it }
    }

    private fun dragNote(intent: MelodyEditIntent.OnDragNote) {
        val (origin, grabbed) = grab(intent.index) ?: return
        val previousMidi = _uiState.value.openedLayer?.notes?.getOrNull(intent.index)?.midi
        // 직전과 견주면 끄는 동안 지나간 다른 화음에 흐름이 붙들린다.
        editLayer(isGesture = true, origin = origin) { layer, state ->
            val grid = state.grid.tick
            val rows = melodyRollRows(layer.instrument)
            val rowOf = grabbed.mapValues { (_, note) -> rows.rowOf(note.midi) }
            // 격자선이 아니라 간격만큼씩 옮겨, 더 잘게 찍은 음표의 음높이만 바꿀 때 박자가 밀리지 않게 한다.
            // 여럿이면 하나라도 끝에 닿는 데서 함께 멈춰 모양을 지킨다.
            val steps = (intent.deltaTick + grid / 2).floorDiv(grid)
                .coerceAtLeast(-(grabbed.values.minOf { it.startTick } / grid))
            val deltaRow = intent.deltaRow.coerceIn(-rowOf.values.min(), rows.lastIndex - rowOf.values.max())
            state to layer.withNotes(
                grabbed.mapValues { (index, note) ->
                    note.copy(startTick = note.startTick + steps * grid, midi = rows[rowOf.getValue(index) + deltaRow].midi)
                },
            )
        }
        val layer = _uiState.value.openedLayer ?: return
        val note = layer.notes.getOrNull(intent.index)
        if (note == null || note.midi == previousMidi) return
        if (layer.instrument.isDrums) strikeNote(note.pitch) else holdNote(SoundHolder.Note, note.pitch)
    }

    private fun dragNoteEnd(intent: MelodyEditIntent.OnDragNoteEnd) {
        val grabbed = grab(intent.index)?.second?.get(intent.index) ?: return
        editLayer(isGesture = true) { layer, state ->
            val grid = state.grid.tick
            val draggedEnd = grabbed.endTick + intent.deltaTick
            val firstLine = state.score.gridCellAt(grabbed.startTick, grid).last + 1
            val lines = state.score.gridCellAt(draggedEnd.coerceAtLeast(0), grid).let { listOf(it.last + 1, it.first) }
            val nearestLine = lines.minBy { abs(draggedEnd - it) }.coerceAtLeast(firstLine)
            // 간격보다 짧은 음표의 끝을 건드리기만 해도 늘어나지 않게, 잡기 전의 끝에도 붙는다
            val endTick = if (abs(intent.deltaTick) <= abs(draggedEnd - nearestLine)) grabbed.endTick else nearestLine
            state to layer.withNotes(mapOf(intent.index to grabbed.copy(lengthTick = endTick - grabbed.startTick)))
        }
        touchNote(intent.index)
    }

    private fun MelodyNoteLayer.withNotes(replaced: Map<Int, MelodyNote>) =
        copy(notes = notes.mapIndexed { index, note -> replaced[index] ?: note })

    private fun dropCoveredNotes() {
        val (_, grabbed) = grabbedNotes ?: return
        editLayer(isGesture = true) { layer, state ->
            if (grabbed.all { (index, before) -> layer.notes.getOrNull(index) == before }) return@editLayer state to layer
            val kept = layer.notes.indicesNotCoveredBy(grabbed.keys)
            state.copy(selectedNoteIndices = kept.indices.filterTo(mutableSetOf()) { kept[it] in state.selectedNoteIndices }) to
                layer.copy(notes = kept.map(layer.notes::get))
        }
    }

    private fun deleteNotes(indices: Set<Int>) {
        loseGrab()
        editLayer { layer, state ->
            state.copy(selectedNoteIndices = emptySet()) to layer.copy(notes = layer.notes.filterIndexed { i, _ -> i !in indices })
        }
    }

    /** 고른 음표를 바로 뒤에 붙이고 복제본을 고른다. 이어서 누르면 같은 리듬이 반복된다. */
    private fun duplicateNotes() {
        // 끌던 것을 놓기 전에 눌렀으면 손을 뗄 때의 정리가 돌지 않는다
        dropCoveredNotes()
        loseGrab()
        editLayer { layer, state ->
            val source = state.selectedNoteIndices.mapNotNull(layer.notes::getOrNull)
            if (source.isEmpty()) return@editLayer state to layer
            val offset = duplicateOffsetTick(source, state.score)
            val copies = source.map { it.copy(startTick = it.startTick + offset) }
            val notes = layer.notes + copies
            val kept = notes.indicesNotCoveredBy((layer.notes.size until notes.size).toSet())
            state.copy(
                selectedNoteIndices = (kept.size - copies.size until kept.size).toSet(),
                addedTicks = copies.minOf { it.startTick }..copies.maxOf { it.endTick },
            ) to layer.copy(notes = kept.map(notes::get))
        }
    }

    /** 들려줄 자리는 음표들이 있는 마디다. [fromTick] 이 그 안이면 거기서부터다. */
    private fun startVarying(layerIndex: Int, indices: Set<Int>, fromTick: Int) = _uiState.update { state ->
        val score = state.score
        val notes = (score.layers[layerIndex] as MelodyNoteLayer).notes.filterIndexed { index, _ -> index in indices }
        if (notes.isEmpty()) return@update state
        val bar = score.ticksPerBar
        val firstTick = notes.minOf { it.startTick } / bar * bar
        val endTick = (notes.maxOf { it.endTick } + bar - 1) / bar * bar
        val startTick = if (fromTick in firstTick until endTick) fromTick / bar * bar else firstTick
        state.copy(
            varying = MelodyEditUiState.VaryingNotes(layerIndex, indices, startTick until endTick, score.variationsOf(layerIndex, indices)),
        )
    }

    private fun playVariation(variation: NoteVariation) {
        stopVariation()
        val varying = _uiState.value.varying ?: return
        val score = varying.options[variation]?.score ?: return
        if (playbackController.isPlaying) playbackController.pause()
        val endTick = varying.ticks.last + 1
        melodyPlayer.play(score.withoutNotesFrom(endTick), score.msOf(varying.ticks.first), materialLoader::pcmOf)
        _uiState.update { it.copy(varying = varying.copy(sounding = variation)) }
        variationFollower = viewModelScope.launch {
            while (melodyPlayer.isPlaying && (melodyPlayer.currentPositionMs ?: 0) < score.msOf(endTick)) delay(POSITION_POLLING_INTERVAL)
            stopVariation()
        }
    }

    private fun stopVariation() {
        val varying = _uiState.value.varying ?: return
        if (varying.sounding == null) return
        melodyPlayer.pause()
        _uiState.update { it.copy(varying = varying.copy(sounding = null)) }
        variationFollower?.cancel()
    }

    private fun chooseVariation(variation: NoteVariation) {
        stopVariation()
        val (layerIndex, indices) = _uiState.value.varying ?: return
        _uiState.update { it.copy(varying = null) }
        edit { state ->
            // 들어 보는 사이 가져오던 음원이 레이어로 더해졌을 수 있다.
            val (score, varied) = state.score.variationsOf(layerIndex, indices)[variation] ?: return@edit state
            state.copy(score = score, selectedNoteIndices = if (layerIndex == state.openedLayerIndex) varied else emptySet())
        }
    }

    private fun openChords() {
        releaseAll()
        val state = _uiState.value
        val placement = chordPlacementAt(state.score, state.positionMs, state.openedLayerIndex)
        if (placement.layerCountAfter > MelodyScore.MAX_LAYER_COUNT) return showNoLayerForChords(placement.layerCountAfter)
        _uiState.update { it.copy(chordPlacement = placement, clickedLink = null) }
    }

    private fun reopenChords(sectionIndex: Int, link: Int) {
        releaseAll()
        val score = _uiState.value.score
        val section = score.chordSections.getOrNull(sectionIndex) ?: return
        _uiState.update { it.copy(chordPlacement = score.reopening(section), clickedLink = link) }
    }

    /** 다른 화면이 곡을 덮기 전에, 끌던 것과 울리던 것을 놓는다. */
    private fun releaseAll() {
        // 끌던 것을 놓기 전에 눌렀으면 손을 뗄 때의 정리가 돌지 않는다
        dropCoveredNotes()
        loseGrab()
        soundHolder?.let(::releaseNote)
        if (_uiState.value.isPlaying) pause()
    }

    private fun pasteChords(chords: ChordPerformance) {
        val opened = _uiState.value.chordPlacement ?: return
        _uiState.update { it.copy(chordPlacement = null) }
        // 고르는 사이 가져오던 음원이 레이어로 더해졌을 수 있다.
        val score = _uiState.value.score
        val placement = opened.section?.let(score::reopening) ?: opened.copy(score = score)
        val placed = placement.place(chords)
        val layerCount = placed.performance.score.layers.size
        if (layerCount > MelodyScore.MAX_LAYER_COUNT) return showNoLayerForChords(layerCount)
        if (opened.section != null) {
            // 고치던 자리로 돌아오므로 재생선과 연 레이어는 그대로 둔다. 고른 음표는 순번이 밀린다.
            edit { it.copy(score = placed.performance.score, selectedNoteIndices = emptySet()) }
            return
        }
        edit {
            it.copy(
                score = placed.performance.score,
                openedLayerIndex = placed.layerIndex,
                selectedNoteIndices = placed.noteIndices.toSet(),
                addedTicks = placed.performance.cues.first().startTick..placed.endTick,
            )
        }
        _uiState.update { it.copy(positionMs = it.score.msOf(placed.endTick)) }
    }

    private fun showNoLayerForChords(neededLayerCount: Int) {
        val shortage = neededLayerCount - MelodyScore.MAX_LAYER_COUNT
        eventChannel.trySend(MelodyEditEvent.ShowToast("화음을 넣을 레이어가 모자랍니다. 레이어를 ${shortage}개 지워 주세요."))
    }

    /** 연 레이어의 음표를 고친다. 붙인 화음의 흐름은 [origin] 에서 옮긴 만큼 따라간다. */
    private fun editLayer(
        isGesture: Boolean = false,
        origin: MelodyScore = _uiState.value.score,
        transform: (MelodyNoteLayer, MelodyEditUiState) -> Pair<MelodyEditUiState, MelodyNoteLayer>,
    ): Boolean = edit(isGesture) { state ->
        val layerIndex = state.openedLayerIndex ?: return@edit state
        val layer = state.openedLayer ?: return@edit state
        val (newState, newLayer) = transform(layer, state)
        val score = state.score.copy(layers = state.score.layers.mapIndexed { i, it -> if (i == layerIndex) newLayer else it })
        newState.copy(score = score.trackingChordsFrom(origin))
    }

    /** 악보가 바뀌었을 때만 되돌릴 자리를 남기고 소리와 저장에 반영한다. */
    private fun edit(isGesture: Boolean = false, transform: (MelodyEditUiState) -> MelodyEditUiState): Boolean {
        val before = _uiState.value
        if (before.isLoading) return false
        val after = transform(before)
        if (after.score == before.score) {
            // 똑같은 음표가 이미 있는 자리에 복제하면 악보는 그대로여도 선택은 복제본으로 옮겨 가야 한다
            _uiState.update {
                it.copy(selectedNoteIndices = after.selectedNoteIndices, addedTicks = after.addedTicks)
            }
            return false
        }
        if (isGesture) history.recordOnce(before.score) else history.record(before.score)
        publish(after)
        return true
    }

    private fun loseGrab() {
        if (grabbedNotes != null || grabbedTimeline != null) isGrabLost = true
        grabbedNotes = null
        grabbedTimeline = null
    }

    private fun restore(score: MelodyScore) {
        loseGrab()
        val state = _uiState.value
        // 레이어가 생기거나 사라지면 같은 순번이 다른 레이어를 가리킬 수 있다. 내용이 같은 레이어도 있어 인스턴스로 가린다.
        val isSameLayers = score.layers.size == state.score.layers.size
        fun isSameLayerAt(index: Int) = isSameLayers || score.layers.getOrNull(index) === state.score.layers.getOrNull(index)
        publish(
            state.copy(
                score = score,
                openedLayerIndex = state.openedLayerIndex?.takeIf(::isSameLayerAt),
                selectedNoteIndices = emptySet(),
                addedTicks = null,
                selectedAudioLayerIndex = state.selectedAudioLayerIndex?.takeIf(::isSameLayerAt),
                selectedClipIndex = null,
            ),
        )
    }

    private fun publish(state: MelodyEditUiState) {
        val previousBpm = _uiState.value.score.bpm
        val bpm = state.score.bpm
        if (bpm != previousBpm && _uiState.value.isPlaying) pause()
        _uiState.update {
            state.copy(
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                isPlaying = it.isPlaying,
                // 빠르기가 바뀌어도 같은 박에 머문다.
                positionMs = it.positionMs * previousBpm / bpm,
            )
        }
        if (_uiState.value.isPlaying) melodyPlayer.setScore(state.score)
        autoSaveTimer?.cancel()
        autoSaveTimer = viewModelScope.launch {
            delay(AUTO_SAVE_DELAY)
            store()
        }
    }

    private fun store() {
        autoSaveTimer?.cancel()
        val state = _uiState.value
        if (state.isLoading || state.score == storedScore) return
        storedScore = state.score
        autoSave = autoSaveScope.launch {
            autoSaveMutex.withLock { updateMelodyScoreUseCase(projectId, state.score) }.onFailure {
                storedScore = null
                eventChannel.trySend(MelodyEditEvent.ShowToast("멜로디를 저장하지 못했습니다. 저장 공간을 확인해 주세요."))
            }
        }
    }

    /** 재생 중에는 고친 음표가 이미 곡 안에서 들린다. */
    private fun holdNote(holder: SoundHolder, pitch: Double) {
        val instrument = _uiState.value.openedLayer?.instrument ?: return
        if (_uiState.value.isPlaying) return
        if (soundHolder == holder) melodyPlayer.moveHeldNote(pitch) else melodyPlayer.holdNote(instrument, pitch)
        soundHolder = holder
    }

    private fun releaseNote(holder: SoundHolder) {
        if (soundHolder != holder) return
        soundHolder = null
        melodyPlayer.releaseNote()
    }

    /** 짧게 한 번 낸다. */
    private fun strikeNote(pitch: Double) {
        soundHolder = null
        holdNote(SoundHolder.Note, pitch)
        releaseNote(SoundHolder.Note)
    }

    private fun seek(positionMs: Long) {
        val state = _uiState.value
        val clamped = positionMs.coerceIn(0, state.timelineMs)
        if (state.isPlaying && !isSeekingWhilePlaying) {
            isSeekingWhilePlaying = true
            melodyPlayer.pause()
        }
        _uiState.update { it.copy(positionMs = clamped) }
    }

    private fun endSeek() {
        if (!isSeekingWhilePlaying) return
        isSeekingWhilePlaying = false
        val state = _uiState.value
        melodyPlayer.play(state.score, state.positionMs, materialLoader::pcmOf)
    }

    private fun togglePlayback() {
        val state = _uiState.value
        if (state.isPlaying) {
            pause()
            return
        }
        if (state.score.isSilent) return
        // 마지막 음 뒤에서 누르면 처음부터 듣는 것으로 본다.
        val startAtMs = state.positionMs.takeIf { it < state.score.endMs } ?: 0L
        if (playbackController.isPlaying) playbackController.pause()
        soundHolder = null
        melodyPlayer.play(state.score, startAtMs, materialLoader::pcmOf)
        _uiState.update { it.copy(isPlaying = true, positionMs = startAtMs) }
    }

    private fun pause() {
        // 위치는 폴링 간격만큼 늦으므로 멈춘 자리를 재생기에서 직접 읽는다.
        val positionMs = melodyPlayer.currentPositionMs.takeUnless { isSeekingWhilePlaying }
        isSeekingWhilePlaying = false
        melodyPlayer.pause()
        _uiState.update { it.copy(isPlaying = false, positionMs = positionMs ?: it.positionMs) }
    }

    private suspend fun pollPosition() {
        while (true) {
            if (_uiState.value.isPlaying && !isSeekingWhilePlaying) {
                val isPlaying = melodyPlayer.isPlaying
                val positionMs = melodyPlayer.currentPositionMs
                _uiState.update { it.copy(isPlaying = isPlaying, positionMs = positionMs ?: it.positionMs) }
            }
            delay(POSITION_POLLING_INTERVAL)
        }
    }

    /** 소리를 만드는 데 수십 초가 걸려 백그라운드 작업에 맡기고 화면을 닫는다. */
    private fun saveAsSong(newMediaName: String?) {
        if (!_uiState.value.canSave || _uiState.value.saveBlocker != null) return
        viewModelScope.launch {
            // 백그라운드 작업은 저장된 악보를 읽는다.
            store()
            autoSave?.join()
            if (storedScore != _uiState.value.score) return@launch

            reserveMelodySaveUseCase(projectId).onFailure {
                eventChannel.send(MelodyEditEvent.ShowToast(it.message.toString()))
                return@launch
            }
            startMelodySave.start(projectId, newMediaName)
                .onSuccess {
                    notificationNotice.onResultWorkStarted()
                    eventChannel.send(MelodyEditEvent.ShowToast("저장을 시작했어요. 완료되면 알려드릴게요."))
                    eventChannel.send(MelodyEditEvent.NavigateToBack)
                }
                .onFailure {
                    releaseMelodySaveUseCase(projectId)
                    eventChannel.send(MelodyEditEvent.ShowToast(it.message ?: "저장을 시작하지 못했습니다."))
                }
        }
    }

    /** 소리를 만드는 스레드가 부른다. */
    fun pcmOf(material: MelodyMaterial): MelodyPcm? = materialLoader.pcmOf(material)

    override fun onCleared() {
        store()
        melodyPlayer.release()
        // 실행 취소로 돌아올 수 없게 된 뒤에 치운다. 음원을 놓기 전에는 쓰는 중으로 본다.
        autoSaveScope.launch {
            autoSave?.join()
            materialLoader.awaitReleased()
            deleteUnusedMelodyMaterialsUseCase()
        }
        super.onCleared()
    }

    private companion object {
        val AUTO_SAVE_DELAY = 1_000.milliseconds
        val POSITION_POLLING_INTERVAL = 100.milliseconds
    }
}

private enum class SoundHolder { Key, Note }
