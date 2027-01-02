package com.kintmin.presentation.ui.ear_training.arcade

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchLastArcadeGameUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ArcadeViewModel(
    melodyPlayer: MelodyPlayer,
    private val playbackController: PlaybackController,
    fetchArcadeBestFlowUseCase: FetchArcadeBestFlowUseCase,
    fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    private val fetchLastArcadeGameUseCase: FetchLastArcadeGameUseCase,
) : ViewModel() {

    private val picked = MutableStateFlow<ArcadeUiState?>(null)

    /** 무엇을 골라 둘지 읽기 전에는 null 이다. */
    val uiState: StateFlow<ArcadeUiState?> =
        combine(picked, fetchArcadeBestFlowUseCase(), fetchSeaCreatureGrowthFlowUseCase()) { state, bests, growth ->
            state?.copy(bests = bests, creature = growth.creature)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        picked.update { it?.copy(soundingCell = sounding?.cell) }
    }

    /** 들려줄 소리를 차례로 내는 일. */
    private var listening: Job? = null

    private val intents = Channel<ArcadeIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        viewModelScope.launch { picked.value = ArcadeUiState.of(fetchLastArcadeGameUseCase()) }
    }

    fun sendIntent(intent: ArcadeIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ArcadeIntent) {
        when (intent) {
            is ArcadeIntent.OnSelectGame -> select(intent.game)
            is ArcadeIntent.OnClickSample ->
                if (picked.value?.playingSample == intent.index) stop() else listen(intent.index..intent.index)
            ArcadeIntent.OnStop -> stop()
        }
    }

    private fun select(game: ArcadeGame?) {
        stop()
        val state = ArcadeUiState.of(game)
        picked.value = state
        listen(state.samples.indices)
    }

    private fun listen(indices: IntRange) {
        stop()
        val samples = picked.value?.samples ?: return
        listening = viewModelScope.launch {
            for (index in indices) {
                // 듣는 사이 사용자가 다시 튼 곡을 또 멈추지 않는다.
                if (index > indices.first && playbackController.isPlaying) break
                picked.update { it?.copy(playingSample = index) }
                player.playToEnd(EarTestPart.QUESTION, samples[index].sound)
                delay(BETWEEN_SAMPLES)
            }
            picked.update { it?.copy(playingSample = null) }
        }
    }

    private fun stop() {
        listening?.cancel()
        player.stop()
        picked.update { it?.copy(playingSample = null) }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    private companion object {
        val BETWEEN_SAMPLES = 200.milliseconds
    }
}
