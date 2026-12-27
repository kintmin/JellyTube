package com.kintmin.presentation.ui.ear_training.lesson

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.rule.nextPitchQuestion
import com.kintmin.domain.ear_training.rule.soundOfKey
import com.kintmin.domain.ear_training.rule.soundOfScale
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.lesson.navigation.LessonScreenRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class LessonViewModel(
    savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
    fetchTrainingFlowUseCase: FetchTrainingFlowUseCase,
) : ViewModel() {

    private val lesson = EarLesson.valueOf(savedStateHandle.toRoute<LessonScreenRoute>().lessonName)

    /** 건반과 음계가 같은 높이에서 울리게 한 문제로 둘 다 낸다. */
    private val keyboard = (lesson.questions as? LessonQuestions.Pitches)?.let { nextPitchQuestion(it, previous = null) }
    private val sounds = keyboard?.let { listOf(it.soundOfScale()) } ?: lesson.sounds()

    private val listening = MutableStateFlow(LessonUiState(lesson))

    val uiState: StateFlow<LessonUiState> = combine(listening, fetchTrainingFlowUseCase()) { state, training ->
        state.copy(progress = training.progresses[lesson])
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LessonUiState(lesson),
    )

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        listening.update {
            it.copy(playingSound = it.playingSound.takeIf { sounding != null }, soundingKey = (sounding?.step as? EarTestStep.Key)?.key)
        }
    }

    private val intents = Channel<LessonIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
    }

    fun sendIntent(intent: LessonIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: LessonIntent) {
        when (intent) {
            is LessonIntent.OnClickSound -> if (listening.value.playingSound == intent.index) player.stop() else play(intent.index)
            is LessonIntent.OnClickKey -> keyboard?.let { player.play(it.soundOfKey(intent.key)) }
            LessonIntent.OnStop -> player.stop()
        }
    }

    private fun play(index: Int) {
        player.play(EarTestPart.QUESTION, sounds[index])
        listening.update { it.copy(playingSound = index) }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
