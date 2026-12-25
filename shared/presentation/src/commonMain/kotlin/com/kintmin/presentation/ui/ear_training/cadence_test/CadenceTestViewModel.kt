package com.kintmin.presentation.ui.ear_training.cadence_test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextCadenceQuestion
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfCadence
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

class CadenceTestViewModel(
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CadenceTestUiState.of(EarTestLevel.BEGINNER))
    val uiState: StateFlow<CadenceTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<CadenceTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: CadenceTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: CadenceTestIntent) {
        when (intent) {
            is CadenceTestIntent.OnSelectTonality -> restart(tonality = intent.tonality)
            is CadenceTestIntent.OnSelectLevel -> restart(level = intent.level)
            CadenceTestIntent.OnClickProceed -> proceed()
            is CadenceTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is CadenceTestIntent.OnClickCadence -> clickCadence(intent.cadence)
            CadenceTestIntent.OnStop -> player.stop()
        }
    }

    private fun restart(level: EarTestLevel = _uiState.value.level, tonality: Tonality = _uiState.value.question.tonality) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = CadenceTestUiState.of(level, tonality)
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
                        question = nextCadenceQuestion(it.level, it.question.tonality, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenCadence = null,
                    )
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun clickCadence(cadence: Cadence) {
        val state = _uiState.value
        when (state.phase) {
            Phase.READY -> Unit
            Phase.ANSWERING -> _uiState.update { it.copy(chosenCadence = cadence) }
            Phase.GRADED -> player.play(state.question.soundOfCadence(cadence))
        }
    }

    private fun play(part: EarTestPart) =
        player.play(part, _uiState.value.run { question.soundOf(part, chosenCadence) })

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
