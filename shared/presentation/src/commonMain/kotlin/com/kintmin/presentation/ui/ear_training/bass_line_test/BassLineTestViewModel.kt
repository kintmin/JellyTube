package com.kintmin.presentation.ui.ear_training.bass_line_test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.bassLineKeys
import com.kintmin.domain.ear_training.rule.nextBassLineQuestion
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfKey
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

class BassLineTestViewModel(
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BassLineTestUiState.of(Tonality.MAJOR))
    val uiState: StateFlow<BassLineTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<BassLineTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: BassLineTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: BassLineTestIntent) {
        when (intent) {
            is BassLineTestIntent.OnSelectTonality -> selectTonality(intent.tonality)
            BassLineTestIntent.OnClickProceed -> proceed()
            is BassLineTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is BassLineTestIntent.OnClickKey -> clickKey(intent.key)
            is BassLineTestIntent.OnClickSlot -> clearSlot(intent.index)
            BassLineTestIntent.OnStop -> player.stop()
        }
    }

    private fun selectTonality(tonality: Tonality) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = BassLineTestUiState.of(tonality)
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
                        question = nextBassLineQuestion(it.question.tonality, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenKeys = BassLineTestUiState.EMPTY_KEYS,
                    )
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun clickKey(key: Int) {
        val state = _uiState.value
        if (key !in state.question.tonality.bassLineKeys) return
        when (state.phase) {
            Phase.READY -> Unit
            Phase.ANSWERING -> state.nextSlot?.let { setSlot(it, key) }
            Phase.GRADED -> player.play(state.question.soundOfKey(key))
        }
    }

    private fun clearSlot(index: Int) {
        if (_uiState.value.phase == Phase.ANSWERING) setSlot(index, key = null)
    }

    private fun setSlot(index: Int, key: Int?) = _uiState.update { state ->
        state.copy(chosenKeys = state.chosenKeys.mapIndexed { i, chosen -> if (i == index) key else chosen })
    }

    private fun play(part: EarTestPart) = player.play(part, _uiState.value.question.soundOf(part))

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
