package com.kintmin.presentation.ui.karaoke_pitch_edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.karaoke_pitch.model.KaraokePitchStatus
import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.domain.karaoke_pitch.usecase.GetKaraokePitchStatusUseCase
import com.kintmin.domain.karaoke_pitch.usecase.SaveKaraokePitchNotesUseCase
import com.kintmin.presentation.mvi.EditHistory
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.KaraokePlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.karaoke_pitch_edit.navigation.KaraokePitchEditScreenRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/** 보기 화면처럼 원본 음원에 맞춘다. 음표의 시각이 원본 기준이다. */
class KaraokePitchEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val fetchAudioMediaDetailFlowUseCase: FetchAudioMediaDetailFlowUseCase,
    private val getKaraokePitchStatusUseCase: GetKaraokePitchStatusUseCase,
    private val saveKaraokePitchNotesUseCase: SaveKaraokePitchNotesUseCase,
    private val karaokePlayer: KaraokePlayer,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<KaraokePitchEditScreenRoute>()
    private val audioMediaId = route.audioMediaId
    private var audioFileFullPath: String? = null
    private var hasStartedPlayback = false
    private var savedNotes: List<PitchNote> = emptyList()
    private val history = EditHistory<Step>()

    private val _uiState = MutableStateFlow(
        KaraokePitchEditUiState.getEmpty().copy(
            positionMs = route.positionMs,
            guideVolume = route.guideVolume,
            originalVolume = route.originalVolume,
        ),
    )
    val uiState: StateFlow<KaraokePitchEditUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<KaraokePitchEditEvent>(Channel.BUFFERED)
    val eventFlow: Flow<KaraokePitchEditEvent> = eventChannel.receiveAsFlow()

    init {
        karaokePlayer.setGuideVolume(route.guideVolume)
        karaokePlayer.setOriginalVolume(route.originalVolume)
        viewModelScope.launch { load() }
        viewModelScope.launch { closeWhenSoundReplaced() }
        viewModelScope.launch { pollPosition() }
    }

    private val intents = Channel<KaraokePitchEditIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: KaraokePitchEditIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: KaraokePitchEditIntent) {
        when (intent) {
            KaraokePitchEditIntent.OnClickPlayPause -> togglePlayback()

            is KaraokePitchEditIntent.OnSeek -> seek(intent.positionMs)

            is KaraokePitchEditIntent.OnChangeGuideVolume -> {
                karaokePlayer.setGuideVolume(intent.volume)
                _uiState.update { it.copy(guideVolume = intent.volume) }
            }

            is KaraokePitchEditIntent.OnChangeOriginalVolume -> {
                karaokePlayer.setOriginalVolume(intent.volume)
                _uiState.update { it.copy(originalVolume = intent.volume) }
            }

            is KaraokePitchEditIntent.OnTapNote -> {
                val note = _uiState.value.notes.getOrNull(intent.index) ?: return
                _uiState.update { it.copy(selectedIndices = setOf(intent.index)) }
                preview(note.midi)
            }

            is KaraokePitchEditIntent.OnTapEmpty -> {
                _uiState.update { it.copy(selectedIndices = emptySet()) }
                seek(intent.positionMs)
            }

            is KaraokePitchEditIntent.OnLongPressEmpty -> insert(intent.positionMs, intent.midi)

            is KaraokePitchEditIntent.OnDragSelectionBox -> _uiState.update {
                val box = intent.box
                it.copy(
                    selectionBox = box,
                    selectedIndices = it.sheet.indicesIn(box.fromMs, box.toMs, box.fromMidi, box.toMidi),
                )
            }

            KaraokePitchEditIntent.OnSelectionBoxEnded -> _uiState.update { it.copy(selectionBox = null) }

            is KaraokePitchEditIntent.OnGrabStarted -> {
                history.endGesture()
                _uiState.update { it.copy(grabbedEdge = intent.edge, isGrabbing = true) }
            }

            is KaraokePitchEditIntent.OnDragEdge -> edit(isGesture = true) {
                it.copy(notes = it.sheet.resizeEdge(intent.index, intent.edge, intent.positionMs).notes)
            }

            is KaraokePitchEditIntent.OnDragPitch -> setMidi(intent.index, intent.midi, isGesture = true)

            KaraokePitchEditIntent.OnGrabEnded -> {
                history.endGesture()
                _uiState.update { it.copy(grabbedEdge = null, isGrabbing = false) }
            }

            is KaraokePitchEditIntent.OnClickStepPitch -> {
                val indices = _uiState.value.selectedIndices
                val changed = edit { it.copy(notes = it.sheet.transpose(indices, intent.semitones).notes) }
                // 여러 음을 옮겼으면 미리듣기로 고를 한 음이 없다
                if (changed) _uiState.value.selectedNote?.let { preview(it.midi) }
            }

            KaraokePitchEditIntent.OnClickDelete -> {
                val indices = _uiState.value.selectedIndices
                if (indices.isEmpty()) return
                edit { it.copy(notes = it.sheet.delete(indices).notes, selectedIndices = emptySet()) }
            }

            KaraokePitchEditIntent.OnClickInsert -> {
                val state = _uiState.value
                insert(state.positionMs, state.sheet.midiNear(state.positionMs))
            }

            is KaraokePitchEditIntent.OnClickShift -> edit(isGesture = true) {
                val shifted = it.sheet.shift(intent.deltaMs).notes
                val appliedMs = (shifted.firstOrNull()?.startMs ?: 0L) - (it.notes.firstOrNull()?.startMs ?: 0L)
                it.copy(notes = shifted, shiftedMs = it.shiftedMs + appliedMs)
            }

            KaraokePitchEditIntent.OnClickUndo -> {
                val state = _uiState.value
                history.undo(Step(state.notes, state.shiftedMs))?.let(::restore)
            }

            KaraokePitchEditIntent.OnClickRedo -> {
                val state = _uiState.value
                history.redo(Step(state.notes, state.shiftedMs))?.let(::restore)
            }

            KaraokePitchEditIntent.OnClickSave -> save()
        }
    }

    private suspend fun load() {
        val audioMedia = fetchAudioMediaDetailFlowUseCase(audioMediaId)
            .map { aggregates -> aggregates.firstOrNull()?.audioMedia }
            .filterNotNull()
            .first()
        audioFileFullPath = audioMedia.audioFile.location
        val notes = try {
            (getKaraokePitchStatusUseCase(audioMediaId) as? KaraokePitchStatus.Analyzed)?.notes
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        if (notes == null) {
            eventChannel.send(KaraokePitchEditEvent.ShowToast("음표를 읽지 못했습니다."))
            eventChannel.send(KaraokePitchEditEvent.NavigateToBack)
            return
        }
        savedNotes = notes
        karaokePlayer.setNotes(notes)
        _uiState.update {
            it.copy(
                title = audioMedia.name,
                durationMs = PitchNoteSheet.durationMsOf(audioMedia.audioDuration?.inWholeMilliseconds, notes),
                notes = notes,
                isLoading = false,
            )
        }
    }

    /** 고치던 음표는 옛 소리의 것이라 새 소리에 저장하면 어긋난다. */
    private suspend fun closeWhenSoundReplaced() {
        fetchAudioMediaDetailFlowUseCase(audioMediaId)
            .mapNotNull { aggregates -> aggregates.firstOrNull()?.audioMedia?.audioFile }
            .distinctUntilChanged { old, new -> !old.isReplacedBy(new) }
            .drop(1)
            .collect {
                eventChannel.send(KaraokePitchEditEvent.ShowToast("곡의 소리가 바뀌어 음표 편집을 닫습니다."))
                eventChannel.send(KaraokePitchEditEvent.NavigateToBack)
            }
    }

    /** 음표가 바뀌었을 때만 되돌릴 자리를 남기고 가이드음에 반영한다. */
    private fun edit(
        isGesture: Boolean = false,
        transform: (KaraokePitchEditUiState) -> KaraokePitchEditUiState,
    ): Boolean {
        val before = _uiState.value
        if (before.isLoading || before.isSaving) return false
        val after = transform(before)
        if (after.notes == before.notes) return false
        val step = Step(before.notes, before.shiftedMs)
        if (isGesture) history.recordOnce(step) else history.record(step)
        publish(after)
        return true
    }

    private fun restore(step: Step) {
        publish(_uiState.value.copy(notes = step.notes, shiftedMs = step.shiftedMs, selectedIndices = emptySet()))
    }

    private fun publish(state: KaraokePitchEditUiState) {
        _uiState.value = state.copy(
            canUndo = history.canUndo,
            canRedo = history.canRedo,
            isDirty = state.notes != savedNotes,
        )
        karaokePlayer.setNotes(state.notes)
    }

    private fun insert(positionMs: Long, midi: Int) {
        val inserted = edit {
            val sheet = it.sheet.insert(positionMs, midi)
            it.copy(notes = sheet.notes, selectedIndices = setOfNotNull(sheet.noteIndexAt(positionMs)))
        }
        if (inserted) _uiState.value.selectedNote?.let { preview(it.midi) }
    }

    private fun setMidi(index: Int, midi: Int, isGesture: Boolean) {
        val changed = edit(isGesture) { it.copy(notes = it.sheet.setMidi(index, midi).notes) }
        if (changed) _uiState.value.notes.getOrNull(index)?.let { preview(it.midi) }
    }

    /** 재생 중에는 가이드음이 이미 그 음을 낸다. */
    private fun preview(midi: Int) {
        if (!karaokePlayer.isPlaying) karaokePlayer.previewNote(midi)
    }

    private fun seek(positionMs: Long) {
        val clamped = positionMs.coerceIn(0, _uiState.value.durationMs)
        if (hasStartedPlayback) karaokePlayer.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
    }

    private fun togglePlayback() {
        val path = audioFileFullPath ?: return
        val state = _uiState.value
        if (karaokePlayer.isPlaying) {
            // 위치는 폴링 간격만큼 늦으므로 멈춘 자리를 재생기에서 직접 읽는다. 음표 추가가 이 자리를 쓴다.
            val positionMs = karaokePlayer.currentPositionMs
            karaokePlayer.pause()
            _uiState.update { it.copy(isPlaying = false, positionMs = positionMs ?: it.positionMs) }
            return
        }
        // 끝에서 다시 누르면 처음부터 듣는 것으로 본다.
        val startAtMs = state.positionMs.takeIf { it < state.durationMs - RESTART_NEAR_END_MS } ?: 0L
        if (playbackController.isPlaying) playbackController.pause()
        karaokePlayer.play(path, state.notes, startAtMs)
        hasStartedPlayback = true
        _uiState.update { it.copy(isPlaying = true, positionMs = startAtMs) }
    }

    private suspend fun pollPosition() {
        while (true) {
            if (_uiState.value.isPlaying) {
                val isPlaying = karaokePlayer.isPlaying
                val positionMs = karaokePlayer.currentPositionMs
                _uiState.update { it.copy(isPlaying = isPlaying, positionMs = positionMs ?: it.positionMs) }
            }
            delay(POSITION_POLLING_INTERVAL)
        }
    }

    private fun save() {
        val state = _uiState.value
        if (state.isLoading || state.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                saveKaraokePitchNotesUseCase(audioMediaId, state.notes)
                savedNotes = state.notes
                eventChannel.send(KaraokePitchEditEvent.NavigateToBack)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                eventChannel.send(KaraokePitchEditEvent.ShowToast("음표를 저장하지 못했습니다."))
            }
        }
    }

    override fun onCleared() {
        karaokePlayer.release()
        super.onCleared()
    }

    /** [shiftedMs] 도 함께 되돌려야 화면의 밀린 값이 음표와 맞는다. */
    private data class Step(val notes: List<PitchNote>, val shiftedMs: Long)

    private companion object {
        val POSITION_POLLING_INTERVAL = 100.milliseconds
        const val RESTART_NEAR_END_MS = 500L
    }
}
