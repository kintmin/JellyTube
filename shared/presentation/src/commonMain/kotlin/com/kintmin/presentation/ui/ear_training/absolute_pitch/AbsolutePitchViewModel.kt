package com.kintmin.presentation.ui.ear_training.absolute_pitch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AbsolutePitchViewModel(melodyPlayer: MelodyPlayer, playbackController: PlaybackController) : ViewModel() {

    private val _uiState = MutableStateFlow(AbsolutePitchUiState())
    val uiState: StateFlow<AbsolutePitchUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private val intents = Channel<AbsolutePitchIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: AbsolutePitchIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: AbsolutePitchIntent) {
        when (intent) {
            AbsolutePitchIntent.OnClickProceed -> proceed()
            AbsolutePitchIntent.OnClickListen -> if (_uiState.value.sounding == null) listen() else player.stop()
            is AbsolutePitchIntent.OnClickKey ->
                if (_uiState.value.isStarted) _uiState.update { it.copy(chosenKey = intent.key) }

            AbsolutePitchIntent.OnClickRestart -> _uiState.value = AbsolutePitchUiState()
            AbsolutePitchIntent.OnStop -> player.stop()
        }
    }

    private fun proceed() {
        val state = _uiState.value
        if (state.isFinished || !state.canProceed) return
        player.stop()
        _uiState.update { it.copy(isStarted = true, answers = it.answers + listOfNotNull(it.chosenKey), chosenKey = null) }
        listen()
    }

    private fun listen() {
        val state = _uiState.value
        state.questions.getOrNull(state.answers.size)?.let { player.play(EarTestPart.WHOLE, it.soundOf(EarTestPart.WHOLE)) }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
