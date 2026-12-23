package com.kintmin.presentation.ui.chord_studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.presentation.mvi.EditHistory
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class ChordStudioViewModel(
    private val melodyPlayer: MelodyPlayer,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChordStudioUiState())
    val uiState: StateFlow<ChordStudioUiState> = _uiState.asStateFlow()

    /** 리듬이나 소리를 바꾸면 다시 들려줄 것. */
    private var heardSample: ChordSample? = null
    private var soundingFollower: Job? = null
    private val history = EditHistory<Step>()

    /** 예제로 변주까지 갈아 끼울 때마다 새것이 된다. */
    private var variationOwner = Any()

    private val intents = Channel<ChordStudioIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: ChordStudioIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ChordStudioIntent) {
        when (intent) {
            is ChordStudioIntent.OnSelectFeeling -> changeSamples { it.copy(feeling = intent.feeling) }
            is ChordStudioIntent.OnSelectStyle -> changeSamples { it.copy(style = intent.style) }
            is ChordStudioIntent.OnSelectPattern -> {
                // 변주에는 치는 방식이 들어 있어, 다시 들려줘도 고른 리듬이 들리지 않는다.
                if (heardSample is ChordSample.Varied) heardSample = null
                changeSound { it.copy(pattern = intent.pattern) }
            }

            is ChordStudioIntent.OnSelectInstrument -> changeSound { it.copy(instrument = intent.instrument) }

            is ChordStudioIntent.OnClickSample ->
                if (_uiState.value.sounding?.sample == intent.sample) stop() else play(intent.sample)

            is ChordStudioIntent.OnClickShowChord -> {
                if (_uiState.value.sounding?.sample != intent.sample) stop()
                _uiState.update { it.copy(openedSample = intent.sample) }
            }

            ChordStudioIntent.OnDismissChord -> {
                stop()
                _uiState.update { it.copy(openedSample = null) }
            }

            is ChordStudioIntent.OnChangeStage -> changeSamples { it.copy(stage = intent.stage) }

            is ChordStudioIntent.OnStartLinking -> {
                changeProgression { intent.progression }
                _uiState.update { it.copy(stage = ChordStudioUiState.Stage.LINKING, openedSample = null) }
            }

            is ChordStudioIntent.OnClickLink -> changeProgression { it?.plus(intent.next) }
            is ChordStudioIntent.OnSelectStart -> changeProgression { it?.copy(start = intent.start) }
            ChordStudioIntent.OnClickUndo -> currentStep()?.let(history::undo)?.let(::restore)
            ChordStudioIntent.OnClickRedo -> currentStep()?.let(history::redo)?.let(::restore)

            is ChordStudioIntent.OnStartVarying -> {
                if (_uiState.value.varied != intent.sample) {
                    currentStep()?.let(history::record)
                    variationOwner = Any()
                }
                showProgression(intent.sample.progression)
                _uiState.update {
                    it.copy(stage = ChordStudioUiState.Stage.VARYING, chosenVariation = intent.sample.variation)
                }
            }

            is ChordStudioIntent.OnSelectTechniqueGroup -> changeSamples { it.copy(techniqueGroup = intent.group) }
            is ChordStudioIntent.OnSelectTempo -> changeVariation { it.copy(tempo = intent.tempo) }

            is ChordStudioIntent.OnToggleTechnique ->
                changeVariation { if (intent.technique in it.techniques) it - intent.technique else it + intent.technique }

            is ChordStudioIntent.OnClickShowTechnique -> {
                if (_uiState.value.sounding?.sample != _uiState.value.varied) stop()
                _uiState.update { it.copy(openedTechnique = intent.technique) }
            }

            ChordStudioIntent.OnDismissTechnique -> _uiState.update { it.copy(openedTechnique = null) }
            ChordStudioIntent.OnStop -> stop()
        }
    }

    private fun changeProgression(change: (ChordProgression?) -> ChordProgression?) {
        val current = currentStep()
        val changed = change(current?.progression) ?: return
        if (current != null && changed != current.progression) history.record(current)
        showProgression(changed)
    }

    private fun currentStep(): Step? =
        _uiState.value.run { progression?.let { Step(it, chosenVariation, variationOwner) } }

    /** 이은 것만 되돌릴 때는 지금 변주를 남기고, 예제로 시작한 것을 넘나들 때만 변주도 그때 것으로 바꾼다. */
    private fun restore(step: Step) {
        if (step.variationOwner !== variationOwner) {
            variationOwner = step.variationOwner
            _uiState.update { it.copy(chosenVariation = step.chosenVariation) }
        }
        showProgression(step.progression)
    }

    private fun showProgression(progression: ChordProgression) {
        val heard = when (val sample = _uiState.value.sounding?.sample) {
            is ChordSample.Linked -> sample.progression
            is ChordSample.Varied -> sample.progression
            else -> null
        }
        // 들어 보던 추천을 이으면 울리던 것이 그대로 이은 화음이라 끊지 않는다.
        if (heard != progression) stop()
        _uiState.update { it.copy(progression = progression, canUndo = history.canUndo, canRedo = history.canRedo) }
    }

    /** 바꾼 것이 귀로만 드러나므로 바로 들려준다. 들어 보던 것을 골랐으면 그대로 두어 끊지 않는다. */
    private fun changeVariation(change: (ChordVariation) -> ChordVariation) {
        _uiState.update { it.copy(chosenVariation = change(it.variation), openedTechnique = null) }
        val varied = _uiState.value.varied
        if (varied != null && varied != _uiState.value.sounding?.sample) play(varied)
    }

    private fun changeSamples(change: (ChordStudioUiState) -> ChordStudioUiState) {
        stop()
        heardSample = null
        _uiState.update(change)
    }

    /** 바꾼 것이 귀로만 드러나므로 바로 들려준다. */
    private fun changeSound(change: (ChordStudioUiState) -> ChordStudioUiState) {
        _uiState.update(change)
        val sample = heardSample ?: _uiState.value.chords.firstOrNull()?.let(ChordSample::Single)
        if (sample != null) play(sample)
    }

    private fun play(sample: ChordSample) {
        stop()
        if (playbackController.isPlaying) playbackController.pause()
        val performance = performChords(sample, _uiState.value.pattern, _uiState.value.instrument)
        melodyPlayer.play(performance.score, startAtMs = 0) { null }
        heardSample = sample
        soundingFollower = viewModelScope.launch {
            while (melodyPlayer.isPlaying) {
                val index = performance.chordIndexAt(melodyPlayer.currentPositionMs ?: 0)
                val sounding = ChordStudioUiState.Sounding(sample, index)
                // 상태를 새로 만들 때마다 추천을 다시 계산하므로 울리는 화음이 바뀔 때만 만든다.
                if (_uiState.value.sounding != sounding) _uiState.update { it.copy(sounding = sounding) }
                delay(POSITION_POLLING_INTERVAL)
            }
            _uiState.update { it.copy(sounding = null) }
        }
    }

    private fun stop() {
        soundingFollower?.cancel()
        melodyPlayer.pause()
        _uiState.update { it.copy(sounding = null) }
    }

    override fun onCleared() {
        melodyPlayer.release()
        super.onCleared()
    }

    private class Step(val progression: ChordProgression, val chosenVariation: ChordVariation?, val variationOwner: Any)

    private companion object {
        val POSITION_POLLING_INTERVAL = 100.milliseconds
    }
}
