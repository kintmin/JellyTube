package com.kintmin.presentation.ui.ear_training.melody_variation_test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.rule.maxVariationCount
import com.kintmin.domain.ear_training.rule.nextMelodyVariationQuestion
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

class MelodyVariationTestViewModel(
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MelodyVariationTestUiState.of(EarTestLevel.BEGINNER))
    val uiState: StateFlow<MelodyVariationTestUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<MelodyVariationTestIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: MelodyVariationTestIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: MelodyVariationTestIntent) {
        when (intent) {
            is MelodyVariationTestIntent.OnSelectLevel -> selectLevel(intent.level)
            MelodyVariationTestIntent.OnClickProceed -> proceed()
            is MelodyVariationTestIntent.OnClickListen ->
                if (_uiState.value.sounding?.part == intent.part) player.stop() else play(intent.part)

            is MelodyVariationTestIntent.OnClickAnswer -> clickAnswer(intent.answer)
            MelodyVariationTestIntent.OnStop -> player.stop()
        }
    }

    private fun selectLevel(level: EarTestLevel) {
        if (_uiState.value.phase == Phase.READY) _uiState.value = MelodyVariationTestUiState.of(level)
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
                        question = nextMelodyVariationQuestion(it.level, previous = it.question),
                        phase = Phase.ANSWERING,
                        chosenAnswers = emptySet(),
                        heardVariation = null,
                    )
                }
                play(EarTestPart.WHOLE)
            }
        }
    }

    private fun clickAnswer(answer: MelodyVariation) {
        val state = _uiState.value
        when (state.phase) {
            Phase.READY -> Unit
            Phase.ANSWERING -> _uiState.update { it.copy(chosenAnswers = it.chosenAnswers.toggled(answer, it.level.maxVariationCount)) }
            Phase.GRADED -> {
                _uiState.update { it.copy(heardVariation = answer) }
                player.play(state.question.soundOfAnswer(answer))
            }
        }
    }

    private fun play(part: EarTestPart) {
        _uiState.update { it.copy(heardVariation = null) }
        player.play(part, _uiState.value.question.soundOf(part))
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}

/** 하나만 고르는 문제에서는 새로 누른 것으로 바뀌고, 여럿을 고르는 문제에서는 다시 누르면 빠진다. */
private fun Set<MelodyVariation>.toggled(variation: MelodyVariation, maxCount: Int): Set<MelodyVariation> = when {
    maxCount == 1 -> setOf(variation)
    variation in this -> this - variation
    size < maxCount -> this + variation
    else -> this
}
