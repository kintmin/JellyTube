package com.kintmin.presentation.ui.ear_training.progression_test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextProgressionQuestion
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfChord
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ProgressionTestViewModel(
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressionTestUiState.of(EarTestLevel.BEGINNER))
    val uiState: StateFlow<ProgressionTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<ProgressionTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: ProgressionTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ProgressionTestIntent) {
        when (intent) {
            is ProgressionTestIntent.OnSelectTonality -> restart(tonality = intent.tonality)
            is ProgressionTestIntent.OnSelectLevel -> restart(level = intent.level)
            ProgressionTestIntent.OnClickProceed -> proceed()
            is ProgressionTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is ProgressionTestIntent.OnClickChord -> clickChord(intent.chord)
            is ProgressionTestIntent.OnClickSlot -> clearSlot(intent.index)
            ProgressionTestIntent.OnStop -> player.stop()
        }
    }

    private fun restart(level: EarTestLevel = _uiState.value.level, tonality: Tonality = _uiState.value.question.tonality) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = ProgressionTestUiState.of(level, tonality)
    }

    private fun proceed() {
        val state = _uiState.value
        if (!state.canProceed) return
        when (state.phase) {
            Phase.READY -> {
                _uiState.update { it.copy(phase = Phase.ANSWERING) }
                play(EarTestPart.WHOLE)
            }

            Phase.ANSWERING -> {
                _uiState.update {
                    it.copy(
                        phase = Phase.GRADED,
                        gradedCount = it.gradedCount + 1,
                        correctCount = it.correctCount + if (it.isCorrect) 1 else 0,
                    )
                }
                play(EarTestPart.SOLUTION)
            }

            Phase.GRADED -> {
                _uiState.update {
                    it.copy(
                        question = nextProgressionQuestion(it.level, it.question.tonality, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenChords = ProgressionTestUiState.EMPTY_CHORDS,
                    )
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun clickChord(chord: ProgressionChord) {
        val state = _uiState.value
        when (state.phase) {
            Phase.READY -> Unit
            Phase.ANSWERING -> state.nextSlot?.let { setSlot(it, chord) }
            Phase.GRADED -> player.play(state.question.soundOfChord(chord))
        }
    }

    private fun clearSlot(index: Int) {
        if (_uiState.value.phase == Phase.ANSWERING) setSlot(index, chord = null)
    }

    private fun setSlot(index: Int, chord: ProgressionChord?) = _uiState.update { state ->
        state.copy(chosenChords = state.chosenChords.mapIndexed { i, chosen -> if (i == index) chord else chosen })
    }

    private fun play(part: EarTestPart) = player.play(part, _uiState.value.question.soundOf(part))

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
