package com.kintmin.presentation.ui.ear_training.wrong_answer_note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.ConfusedPair
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.usecase.FetchWrongAnswerNoteFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.training.choiceSounds
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class WrongAnswerNoteViewModel(
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
    fetchWrongAnswerNoteFlowUseCase: FetchWrongAnswerNoteFlowUseCase,
) : ViewModel() {

    private val listening = MutableStateFlow(WrongAnswerNoteUiState())

    val uiState: StateFlow<WrongAnswerNoteUiState> = combine(listening, fetchWrongAnswerNoteFlowUseCase()) { state, note ->
        state.copy(note = note)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WrongAnswerNoteUiState(),
    )

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        if (sounding == null) listening.update { it.copy(playingPair = null, playingChoice = null) }
    }

    /** 두 소리를 번갈아 눌러 견주는 동안 같은 높이에서 울리게 한 번 만든 것을 다시 쓴다. */
    private val sounds = mutableMapOf<TrainingTask.Pair, List<EarTestSound>>()

    private val intents = Channel<WrongAnswerNoteIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: WrongAnswerNoteIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: WrongAnswerNoteIntent) {
        when (intent) {
            is WrongAnswerNoteIntent.OnClickSound -> {
                val isPlaying = listening.value.let { it.playingPair == intent.pair && it.playingChoice == intent.choice }
                if (isPlaying) player.stop() else play(intent.pair, intent.choice)
            }
            WrongAnswerNoteIntent.OnStop -> player.stop()
        }
    }

    private fun play(pair: ConfusedPair, choice: Int) {
        val task = TrainingTask.Pair(pair.lesson, pair.choices)
        player.play(EarTestPart.QUESTION, sounds.getOrPut(task) { TrainingRun(task).nextQuestions.choiceSounds() }[choice])
        listening.update { it.copy(playingPair = pair, playingChoice = choice) }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
