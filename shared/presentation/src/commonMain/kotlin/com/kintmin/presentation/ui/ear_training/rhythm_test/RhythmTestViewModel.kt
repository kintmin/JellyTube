package com.kintmin.presentation.ui.ear_training.rhythm_test

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.RhythmHit
import com.kintmin.domain.ear_training.rule.nextRhythmQuestion
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.rule.soundOfComparison
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.rhythm_test.navigation.RhythmTestScreenRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RhythmTestViewModel(
    savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val test = savedStateHandle.toRoute<RhythmTestScreenRoute>().test

    private val _uiState = MutableStateFlow(RhythmTestUiState.of(test, EarTestLevel.BEGINNER))
    val uiState: StateFlow<RhythmTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<RhythmTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: RhythmTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: RhythmTestIntent) {
        when (intent) {
            is RhythmTestIntent.OnSelectLevel -> selectLevel(intent.level)
            RhythmTestIntent.OnClickProceed -> proceed()
            is RhythmTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is RhythmTestIntent.OnClickCell -> clickCell(intent.hit)
            RhythmTestIntent.OnStop -> player.stop()
        }
    }

    private fun selectLevel(level: EarTestLevel) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = RhythmTestUiState.of(test, level)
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
                play(_uiState.value.parts.last())
            }

            Phase.GRADED -> {
                _uiState.update {
                    it.copy(
                        question = nextRhythmQuestion(test, it.level, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenHits = emptySet(),
                    )
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun clickCell(hit: RhythmHit) {
        if (_uiState.value.phase != Phase.ANSWERING) return
        _uiState.update { it.copy(chosenHits = if (hit in it.chosenHits) it.chosenHits - hit else it.chosenHits + hit) }
    }

    private fun play(part: EarTestPart) {
        val state = _uiState.value
        val sound = if (part == EarTestPart.SOLUTION) state.question.soundOfComparison(state.chosenHits) else state.question.sound
        player.play(part, sound)
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
