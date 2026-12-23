package com.kintmin.presentation.ui.chord_studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.rule.performChords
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
            is ChordStudioIntent.OnSelectPattern -> changeSound { it.copy(pattern = intent.pattern) }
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

            ChordStudioIntent.OnStop -> stop()
        }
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
                val chord = performance.chordAt(melodyPlayer.currentPositionMs ?: 0)
                _uiState.update { it.copy(sounding = ChordStudioUiState.Sounding(sample, chord)) }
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

    private companion object {
        val POSITION_POLLING_INTERVAL = 100.milliseconds
    }
}
