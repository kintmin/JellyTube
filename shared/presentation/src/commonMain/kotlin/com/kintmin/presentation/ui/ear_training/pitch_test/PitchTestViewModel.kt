package com.kintmin.presentation.ui.ear_training.pitch_test

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.PitchTestPart
import com.kintmin.domain.ear_training.rule.keys
import com.kintmin.domain.ear_training.rule.nextPitchQuestion
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfKey
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.pitch_test.PitchTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.pitch_test.navigation.PitchTestScreenRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class PitchTestViewModel(
    savedStateHandle: SavedStateHandle,
    private val melodyPlayer: MelodyPlayer,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val test = savedStateHandle.toRoute<PitchTestScreenRoute>().test

    private val _uiState = MutableStateFlow(PitchTestUiState(nextPitchQuestion(test, previous = null)))
    val uiState: StateFlow<PitchTestUiState> = _uiState.asStateFlow()

    private var soundingFollower: Job? = null

    private val intents = Channel<PitchTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: PitchTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: PitchTestIntent) {
        when (intent) {
            PitchTestIntent.OnClickProceed -> proceed()
            is PitchTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) stop() else play(intent.part)

            is PitchTestIntent.OnClickKey -> clickKey(intent.key)
            PitchTestIntent.OnStop -> stop()
        }
    }

    private fun proceed() {
        val state = _uiState.value
        if (!state.canProceed) return
        when (state.phase) {
            Phase.READY -> {
                _uiState.update { it.copy(phase = Phase.ANSWERING) }
                play(PitchTestPart.WHOLE)
            }

            Phase.ANSWERING -> {
                _uiState.update {
                    it.copy(
                        phase = Phase.GRADED,
                        gradedCount = it.gradedCount + 1,
                        correctCount = it.correctCount + if (it.isCorrect) 1 else 0,
                    )
                }
                play(PitchTestPart.SOLUTION)
            }

            Phase.GRADED -> {
                _uiState.update {
                    it.copy(
                        question = nextPitchQuestion(test, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenKeys = emptySet(),
                    )
                }
                play(PitchTestPart.WHOLE)
            }
        }
    }

    private fun clickKey(key: Int) {
        val state = _uiState.value
        if (key !in test.keys) return
        when (state.phase) {
            Phase.READY -> Unit
            Phase.ANSWERING -> choose(key)
            Phase.GRADED -> {
                stop()
                playScore(state.question.soundOfKey(key))
            }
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

    private fun play(part: PitchTestPart) {
        stop()
        val sound = _uiState.value.question.soundOf(part)
        playScore(sound.score)
        soundingFollower = viewModelScope.launch {
            while (melodyPlayer.isPlaying) {
                val isLeadIn = (melodyPlayer.currentPositionMs ?: 0) < sound.leadInMs
                _uiState.update { it.copy(sounding = PitchTestUiState.Sounding(part, isLeadIn)) }
                delay(POSITION_POLLING_INTERVAL)
            }
            _uiState.update { it.copy(sounding = null) }
        }
    }

    private fun playScore(score: MelodyScore) {
        if (playbackController.isPlaying) playbackController.pause()
        melodyPlayer.play(score, startAtMs = 0) { null }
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
