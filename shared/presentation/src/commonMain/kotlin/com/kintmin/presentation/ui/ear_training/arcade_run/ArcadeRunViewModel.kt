package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.nextChoiceQuestion
import com.kintmin.domain.ear_training.rule.soundOfChoice
import com.kintmin.domain.ear_training.rule.soundOfQuestion
import com.kintmin.domain.ear_training.rule.soundOfScale
import com.kintmin.domain.ear_training.rule.soundToTonic
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.arcade_run.navigation.ArcadeRunScreenRoute
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class ArcadeRunViewModel(
    private val savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
    private val fetchArcadeBestFlowUseCase: FetchArcadeBestFlowUseCase,
    private val fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    private val fetchNewBadgesFlowUseCase: FetchNewBadgesFlowUseCase,
    private val recordAnsweredQuestionUseCase: RecordAnsweredQuestionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(savedRun())
    val uiState: StateFlow<ArcadeRunUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding) }
    }

    private var startedAtMillis: Long = savedStateHandle[STARTED_AT] ?: nowMillis()
    private var askedAt = TimeSource.Monotonic.markNow()

    /** 소리를 들려주며 다음으로 나아가는 일. */
    private var progress: Job? = null

    private val intents = Channel<ArcadeRunIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        if (_uiState.value.previousGrowth == null) loadPreviousRecord()
        if (!_uiState.value.isPaused) proceed()
    }

    fun sendIntent(intent: ArcadeRunIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ArcadeRunIntent) {
        when (intent) {
            is ArcadeRunIntent.OnClickChoice -> answer(intent.index)
            ArcadeRunIntent.OnClickListenAgain -> listenAgain()
            ArcadeRunIntent.OnClickSkip -> skip()
            ArcadeRunIntent.OnClickRestart -> restart()
            ArcadeRunIntent.OnPause -> pause()
            ArcadeRunIntent.OnResume -> resume()
            ArcadeRunIntent.OnQuit -> _uiState.update { it.copy(isPaused = false) }
        }
    }

    private fun loadPreviousRecord() {
        viewModelScope.launch {
            val best = fetchArcadeBestFlowUseCase().first()[_uiState.value.game] ?: 0
            val growth = fetchSeaCreatureGrowthFlowUseCase().first()
            _uiState.update { it.copy(previousBest = best, previousGrowth = growth) }
        }
    }

    private fun answer(index: Int) {
        val state = _uiState.value
        if (state.isPaused || state.phase != Phase.ASKING) return
        val graded = state.copy(run = state.run.answered(index == state.question.answerIndex), phase = Phase.GRADED, chosen = index)
        _uiState.value = graded
        record(graded, index)
        proceed()
    }

    private fun record(state: ArcadeRunUiState, chosen: Int) {
        val names = state.question.choiceNames
        val answered = AnsweredQuestion(
            answeredAtMillis = nowMillis(),
            sessionStartedAtMillis = startedAtMillis,
            mode = if (state.game == null) EarTrainingMode.ARCADE_MIX else EarTrainingMode.ARCADE_GAME,
            lesson = state.stage.lesson,
            choices = names,
            answer = names[state.question.answerIndex],
            chosen = names[chosen],
            elapsedMillis = askedAt.elapsedNow().inWholeMilliseconds,
        )
        viewModelScope.launch { withContext(NonCancellable) { recordAnsweredQuestionUseCase(answered) } }
    }

    private fun listenAgain() {
        val state = _uiState.value
        if (!state.isPaused && state.canListenAgain) proceed()
    }

    private fun skip() {
        val state = _uiState.value
        if (state.isPaused || !state.canSkip) return
        startProgress { if (state.phase == Phase.INTRO) ask(state.stage) else moveOn() }
    }

    private fun restart() {
        val state = _uiState.value
        if (state.phase != Phase.OVER) return
        startedAtMillis = nowMillis()
        _uiState.value = ArcadeRunUiState.of(state.game).copy(
            previousBest = maxOf(state.previousBest, state.run.hitCount),
            previousGrowth = state.growth,
        )
        proceed()
    }

    private fun pause() {
        val state = _uiState.value
        // 가려진 동안 앱이 종료되면 이것으로 하던 판을 잇는다. 시작하기 전의 기록은 다시 읽으면 이 판에서 답한 것이 섞인다.
        savedStateHandle[HIT_COUNT] = state.run.hitCount
        savedStateHandle[MISS_COUNT] = state.run.missCount
        savedStateHandle[STARTED_AT] = startedAtMillis
        savedStateHandle[PREVIOUS_BEST] = state.previousBest
        savedStateHandle[PREVIOUS_LENGTH] = state.previousGrowth?.lengthMillimeters
        if (state.phase == Phase.OVER) return
        stopProgress()
        _uiState.update { it.copy(isPaused = true) }
    }

    private fun resume() {
        if (!_uiState.value.isPaused) return
        _uiState.update { it.copy(isPaused = false) }
        askedAt = TimeSource.Monotonic.markNow()
        proceed()
    }

    private fun savedRun(): ArcadeRunUiState {
        val state = ArcadeRunUiState.of(
            game = savedStateHandle.toRoute<ArcadeRunScreenRoute>().game,
            hitCount = savedStateHandle[HIT_COUNT] ?: 0,
            missCount = savedStateHandle[MISS_COUNT] ?: 0,
        )
        return state.copy(
            previousBest = savedStateHandle[PREVIOUS_BEST] ?: 0,
            previousGrowth = savedStateHandle.get<Int>(PREVIOUS_LENGTH)?.let(::SeaCreatureGrowth),
            isPaused = STARTED_AT in savedStateHandle && state.phase != Phase.OVER,
        )
    }

    /** 지금 단계를 처음부터 들려주고 다음으로 나아간다. */
    private fun proceed() = startProgress {
        val state = _uiState.value
        when (state.phase) {
            Phase.INTRO -> {
                introduce()
                ask(state.stage)
            }

            Phase.ASKING -> listen(fromTonic = true)
            Phase.GRADED -> {
                review()
                moveOn()
            }

            Phase.OVER -> showNewBadges()
        }
    }

    private fun startProgress(block: suspend () -> Unit) {
        stopProgress()
        progress = viewModelScope.launch { block() }
    }

    private fun stopProgress() {
        progress?.cancel()
        player.stop()
        _uiState.update { it.copy(playedChoice = null) }
    }

    private suspend fun introduce() {
        val state = _uiState.value
        val question = state.question
        when {
            state.run.isMixed -> delay(READ_LONG_NOTICE)
            question is ChoiceQuestion.Pitches && !state.stage.keepsTonic -> delay(READ_LONG_NOTICE)
            question is ChoiceQuestion.Pitches -> {
                delay(READ_NOTICE)
                player.playToEnd(EarTestPart.SOLUTION, question.question.soundOfScale())
            }

            else -> {
                delay(READ_NOTICE)
                question.choiceNames.indices.forEach { playChoice(it) }
            }
        }
        delay(BEFORE_FIRST_QUESTION)
    }

    private suspend fun ask(stage: ArcadeStage) {
        val question = nextChoiceQuestion(stage.questions, previous = _uiState.value.question, stage.keepsTonic)
        _uiState.update { it.copy(stage = stage, question = question, phase = Phase.ASKING, chosen = null) }
        askedAt = TimeSource.Monotonic.markNow()
        listen(fromTonic = !stage.keepsTonic)
    }

    private suspend fun listen(fromTonic: Boolean) =
        player.playToEnd(EarTestPart.QUESTION, _uiState.value.question.soundOfQuestion(fromTonic))

    /** 틀렸으면 고른 소리와 정답을 이어 들려준다. */
    private suspend fun review() {
        val state = _uiState.value
        val question = state.question
        val chosen = state.chosen
        if (state.isCorrect || chosen == null) {
            delay(SHOW_HIT)
            return
        }
        delay(SHOW_MISS)
        playChoice(chosen)
        if (question is ChoiceQuestion.Pitches) {
            player.playToEnd(EarTestPart.SOLUTION, question.question.soundToTonic())
        } else {
            playChoice(question.answerIndex)
        }
    }

    private suspend fun playChoice(index: Int) {
        _uiState.update { it.copy(playedChoice = index) }
        player.playToEnd(EarTestPart.SOLUTION, _uiState.value.question.soundOfChoice(index))
        _uiState.update { it.copy(playedChoice = null) }
        delay(BETWEEN_CHOICES)
    }

    private suspend fun moveOn() {
        val run = _uiState.value.run
        if (run.isOver) {
            _uiState.update { it.copy(phase = Phase.OVER) }
            showNewBadges()
            return
        }
        val stage = run.nextStage()
        if (run.startsStage) {
            val question = nextChoiceQuestion(stage.questions, previous = null, stage.keepsTonic)
            _uiState.update { it.copy(stage = stage, question = question, phase = Phase.INTRO, chosen = null) }
            introduce()
        }
        ask(stage)
    }

    /** 다시 시작할 때까지 지켜본다. 뱃지는 화면 밖에서 따로 남겨, 판이 끝난 뒤에 들어올 수 있다. */
    private suspend fun showNewBadges() =
        fetchNewBadgesFlowUseCase(startedAtMillis).collect { badges -> _uiState.update { it.copy(newBadges = badges) } }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val HIT_COUNT = "hitCount"
        const val MISS_COUNT = "missCount"
        const val STARTED_AT = "startedAt"
        const val PREVIOUS_BEST = "previousBest"
        const val PREVIOUS_LENGTH = "previousLength"

        val READ_NOTICE = 1000.milliseconds
        val READ_LONG_NOTICE = 3000.milliseconds
        val BETWEEN_CHOICES = 200.milliseconds
        val BEFORE_FIRST_QUESTION = 400.milliseconds

        /** 맞힌 표시를 알아볼 만큼만 멈춘다. 더 길면 흐름이 끊긴다. */
        val SHOW_HIT = 620.milliseconds
        val SHOW_MISS = 800.milliseconds
    }
}
