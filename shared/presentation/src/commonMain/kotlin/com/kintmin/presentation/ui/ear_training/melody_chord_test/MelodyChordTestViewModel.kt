package com.kintmin.presentation.ui.ear_training.melody_chord_test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.domain.ear_training.rule.nextMelodyChordQuestion
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfAnswer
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

class MelodyChordTestViewModel(
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MelodyChordTestUiState.of(EarTestLevel.BEGINNER))
    val uiState: StateFlow<MelodyChordTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<MelodyChordTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: MelodyChordTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: MelodyChordTestIntent) {
        when (intent) {
            is MelodyChordTestIntent.OnSelectLevel -> selectLevel(intent.level)
            MelodyChordTestIntent.OnClickProceed -> proceed()
            is MelodyChordTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is MelodyChordTestIntent.OnClickAnswer -> clickAnswer(intent.answer)
            MelodyChordTestIntent.OnStop -> player.stop()
        }
    }

    private fun selectLevel(level: EarTestLevel) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = MelodyChordTestUiState.of(level)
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
                        question = nextMelodyChordQuestion(it.level, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenAnswer = null,
                    )
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun clickAnswer(answer: MelodyChordAnswer) {
        val state = _uiState.value
        when (state.phase) {
            Phase.READY -> Unit
            Phase.ANSWERING -> _uiState.update { it.copy(chosenAnswer = answer) }
            Phase.GRADED -> player.play(state.question.soundOfAnswer(answer))
        }
    }

    private fun play(part: EarTestPart) =
        player.play(part, _uiState.value.run { question.soundOf(part) })

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
