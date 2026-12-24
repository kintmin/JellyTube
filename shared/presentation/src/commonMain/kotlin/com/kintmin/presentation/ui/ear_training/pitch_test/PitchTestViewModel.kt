package com.kintmin.presentation.ui.ear_training.pitch_test

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.keysIn
import com.kintmin.domain.ear_training.rule.nextPitchQuestion
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfKey
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.pitch_test.navigation.PitchTestScreenRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PitchTestViewModel(
    savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val test = savedStateHandle.toRoute<PitchTestScreenRoute>().test

    private val _uiState = MutableStateFlow(PitchTestUiState.of(test, Tonality.MAJOR))
    val uiState: StateFlow<PitchTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<PitchTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PitchTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: PitchTestIntent) {
        when (intent) {
            is PitchTestIntent.OnSelectTonality -> selectTonality(intent.tonality)
            PitchTestIntent.OnClickProceed -> proceed()
            is PitchTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is PitchTestIntent.OnClickKey -> clickKey(intent.key)
            PitchTestIntent.OnStop -> player.stop()
        }
    }

    private fun selectTonality(tonality: Tonality) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = PitchTestUiState.of(test, tonality)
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
                        question = nextPitchQuestion(test, it.question.tonality, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenKeys = emptySet(),
                    )
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun clickKey(key: Int) {
        val state = _uiState.value
        if (key !in test.keysIn(state.question.tonality)) return
        when (state.phase) {
            Phase.READY -> Unit
            Phase.ANSWERING -> choose(key)
            Phase.GRADED -> player.play(state.question.soundOfKey(key))
        }
    }

    /** 하나만 고르는 문제는 새로 누른 것으로 바꾼다. 여럿이면 무엇을 뺄지 알 수 없어 먼저 빼야 더 고를 수 있다. */
    private fun choose(key: Int) = _uiState.update { state ->
        val chosen = state.chosenKeys
        state.copy(
            chosenKeys = when {
                key in chosen -> chosen - key
                !test.isChord -> setOf(key)
                chosen.size < test.noteCount -> chosen + key
                else -> chosen
            },
        )
    }

    private fun play(part: EarTestPart) = player.play(part, _uiState.value.question.soundOf(part))

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
