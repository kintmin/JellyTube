package com.kintmin.presentation.ui.ear_training.melody_dictation_test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.ear_training.rule.nextMelodyDictationQuestion
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.rule.soundFromTonic
import com.kintmin.domain.ear_training.rule.soundOfComparison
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

class MelodyDictationTestViewModel(
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MelodyDictationTestUiState.of(EarTestLevel.BEGINNER))
    val uiState: StateFlow<MelodyDictationTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<MelodyDictationTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: MelodyDictationTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: MelodyDictationTestIntent) {
        when (intent) {
            is MelodyDictationTestIntent.OnSelectTonality -> restart(tonality = intent.tonality)
            is MelodyDictationTestIntent.OnSelectLevel -> restart(level = intent.level)
            MelodyDictationTestIntent.OnClickProceed -> proceed()
            is MelodyDictationTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is MelodyDictationTestIntent.OnSelectBar -> _uiState.update { it.copy(bar = intent.bar) }
            is MelodyDictationTestIntent.OnTapCell ->
                place(intent.cell, intent.step.takeIf { _uiState.value.chosen[intent.cell] != it })

            is MelodyDictationTestIntent.OnPlaceNote -> place(intent.cell, intent.step)
            MelodyDictationTestIntent.OnStop -> player.stop()
        }
    }

    private fun restart(level: EarTestLevel = _uiState.value.level, tonality: Tonality = _uiState.value.question.tonality) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = MelodyDictationTestUiState.of(level, tonality)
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
                    val question = nextMelodyDictationQuestion(it.level, it.question.tonality, previous = it.question)
                    it.copy(question = question, bar = 0, phase = Phase.ANSWERING, chosen = question.given)
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun place(cell: Int, step: Int?) {
        if (!_uiState.value.canPlaceAt(cell)) return
        _uiState.update { it.copy(chosen = if (step == null) it.chosen - cell else it.chosen + (cell to step)) }
    }

    private fun play(part: EarTestPart) {
        val state = _uiState.value
        val sound = when (part) {
            EarTestPart.WHOLE -> state.question.soundFromTonic
            EarTestPart.QUESTION -> state.question.sound
            EarTestPart.SOLUTION -> state.question.soundOfComparison(state.chosen)
        }
        player.play(part, sound)
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
