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
import com.kintmin.domain.ear_training.rule.hitSoundIn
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
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent
import com.kintmin.presentation.ui.ear_training.common.question.AnswerNames
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.common.question.answeredWith
import com.kintmin.presentation.ui.ear_training.common.question.soundOf
import com.kintmin.presentation.ui.ear_training.common.question.updated
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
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

class ArcadeRunViewModel(
    private val savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
    private val fetchArcadeBestFlowUseCase: FetchArcadeBestFlowUseCase,
    private val fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    private val fetchNewBadgesFlowUseCase: FetchNewBadgesFlowUseCase,
    private val recordAnsweredQuestionUseCase: RecordAnsweredQuestionUseCase,
) : ViewModel() {

    private var startedAtMillis: Long = savedStateHandle[STARTED_AT] ?: nowMillis()

    /** 섞어서 한 판의 차례를 시작한 때로 정해, 되살린 판도 같은 차례를 잇는다. */
    private val stageRandom: Random get() = Random(startedAtMillis)

    private val _uiState = MutableStateFlow(savedRun())
    val uiState: StateFlow<ArcadeRunUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { it.copy(sounding = sounding, playingMiss = it.playingMiss.takeIf { sounding != null }) }
    }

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
            is ArcadeRunIntent.OnClickCell -> clickCell(intent)
            ArcadeRunIntent.OnClickConfirm -> confirm()
            ArcadeRunIntent.OnClickListenAgain -> listenAgain()
            ArcadeRunIntent.OnClickSkip -> skip()
            ArcadeRunIntent.OnClickRestart -> restart()
            is ArcadeRunIntent.OnStartScene -> player.play(intent.sound)
            ArcadeRunIntent.OnSkipScene -> player.stop()
            is ArcadeRunIntent.OnClickMissedSound -> playMiss(intent.sound)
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
        val question = _uiState.value.question
        if (question is ArcadeQuestion.Choice) grade(question.copy(chosen = index))
    }

    private fun clickCell(intent: ArcadeRunIntent.OnClickCell) {
        val state = _uiState.value
        val question = state.question
        if (state.isPaused || state.phase != Phase.ASKING || question !is ArcadeQuestion.Grid) return
        val filled = question.asked.answeredWith(AnswerIntent.OnClickCell(intent.hit)) as AskedQuestion.Rhythm
        _uiState.value = state.copy(question = ArcadeQuestion.Grid(filled))
    }

    private fun confirm() {
        val question = _uiState.value.question
        if (question !is ArcadeQuestion.Grid || !question.asked.state.canProceed) return
        grade(ArcadeQuestion.Grid(question.asked.updated(phase = EarTestUiState.Phase.GRADED) as AskedQuestion.Rhythm))
    }

    private fun grade(answered: ArcadeQuestion) {
        val state = _uiState.value
        if (state.isPaused || state.phase != Phase.ASKING) return
        val graded = state.copy(
            run = state.run.answered(answered.isCorrect),
            phase = Phase.GRADED,
            question = answered,
            misses = if (answered.isCorrect) state.misses else state.misses + ArcadeMiss(state.stage.lesson, answered.missedSounds()),
        )
        _uiState.value = graded
        record(graded)
        proceed()
    }

    private fun record(state: ArcadeRunUiState) {
        val names = state.question.answerNames
        val answered = AnsweredQuestion(
            answeredAtMillis = nowMillis(),
            sessionStartedAtMillis = startedAtMillis,
            mode = if (state.game == null) EarTrainingMode.ARCADE_MIX else EarTrainingMode.ARCADE_GAME,
            lesson = state.stage.lesson,
            choices = names.choices,
            answer = names.answer,
            chosen = names.chosen,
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
        _uiState.value = ArcadeRunUiState.of(state.game, random = stageRandom).copy(
            previousBest = maxOf(state.previousBest, state.run.hitCount),
            previousGrowth = state.growth,
        )
        proceed()
    }

    private fun playMiss(sound: MissedSound) {
        val state = _uiState.value
        if (state.phase != Phase.OVER) return
        val isPlaying = state.playingMiss == sound
        player.stop()
        if (isPlaying) return
        player.play(EarTestPart.SOLUTION, sound.sound)
        _uiState.update { it.copy(playingMiss = sound) }
    }

    private fun pause() {
        val state = _uiState.value
        // 가려진 동안 앱이 종료되면 이것으로 하던 판을 잇는다. 시작하기 전의 기록은 다시 읽으면 이 판에서 답한 것이 섞인다.
        savedStateHandle[HIT_COUNT] = state.run.hitCount
        savedStateHandle[MISS_COUNT] = state.run.missCount
        savedStateHandle[STARTED_AT] = startedAtMillis
        savedStateHandle[PREVIOUS_BEST] = state.previousBest
        savedStateHandle[PREVIOUS_LENGTH] = state.previousGrowth?.lengthMillimeters
        if (state.phase == Phase.OVER) {
            player.stop()
            return
        }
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
            random = stageRandom,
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

            Phase.ASKING -> listen()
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
        // 칸을 채우는 문제는 견줄 소리가 없어, 무엇을 채울지 읽을 틈만 준다.
        val question = (state.question as? ArcadeQuestion.Choice)?.question
        when {
            state.run.isMixed || question == null -> delay(READ_LONG_NOTICE)
            question is ChoiceQuestion.Pitches && !state.stage.keepsTonic -> delay(READ_LONG_NOTICE)
            question is ChoiceQuestion.Pitches -> {
                delay(READ_NOTICE)
                player.playToEnd(EarTestPart.SOLUTION, question.question.soundOfScale())
            }

            else -> {
                delay(READ_NOTICE)
                question.choiceNames.indices.forEach { playChoice(question, it) }
            }
        }
        delay(BEFORE_FIRST_QUESTION)
    }

    private suspend fun ask(stage: ArcadeStage) {
        val question = nextArcadeQuestion(stage, previous = _uiState.value.question)
        _uiState.update { it.copy(stage = stage, question = question, phase = Phase.ASKING, playedChoice = null) }
        askedAt = TimeSource.Monotonic.markNow()
        listen()
    }

    private suspend fun listen() {
        val sound = when (val question = _uiState.value.question) {
            is ArcadeQuestion.Choice -> question.question.soundOfQuestion()
            is ArcadeQuestion.Grid -> question.asked.soundOf(EarTestPart.WHOLE)
        }
        player.playToEnd(EarTestPart.QUESTION, sound)
    }

    /** 틀렸으면 고른 소리와 정답을 이어 들려준다. */
    private suspend fun review() {
        val state = _uiState.value
        if (state.isCorrect) {
            state.previousGrowth?.let { player.play(hitSoundIn(it.creature.sea)) }
            delay(SHOW_HIT)
            return
        }
        delay(SHOW_MISS)
        when (val asked = state.question) {
            is ArcadeQuestion.Choice -> reviewChoice(asked)
            is ArcadeQuestion.Grid -> player.playToEnd(EarTestPart.SOLUTION, asked.asked.soundOf(EarTestPart.SOLUTION))
        }
    }

    private suspend fun reviewChoice(asked: ArcadeQuestion.Choice) {
        val question = asked.question
        asked.chosen?.let { playChoice(question, it) }
        if (question is ChoiceQuestion.Pitches) {
            _uiState.update { it.copy(playedChoice = null) }
            player.playToEnd(EarTestPart.SOLUTION, question.question.soundToTonic())
        } else {
            playChoice(question, question.answerIndex)
        }
    }

    /** 다음 소리로 넘어갈 때까지 [index] 를 알린 채로 둔다. 사이에 지우면 글이 깜박인다. */
    private suspend fun playChoice(question: ChoiceQuestion, index: Int) {
        _uiState.update { it.copy(playedChoice = index) }
        player.playToEnd(EarTestPart.SOLUTION, question.soundOfChoice(index))
        delay(BETWEEN_CHOICES)
    }

    private suspend fun moveOn() {
        val run = _uiState.value.run
        if (run.isOver) {
            _uiState.update { it.copy(phase = Phase.OVER, playedChoice = null) }
            showNewBadges()
            return
        }
        val stage = run.nextStage()
        if (run.startsStage) {
            val question = nextArcadeQuestion(stage, previous = null)
            _uiState.update { it.copy(stage = stage, question = question, phase = Phase.INTRO, playedChoice = null) }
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

    private val ArcadeQuestion.answerNames: AnswerNames
        get() = when (this) {
            is ArcadeQuestion.Choice -> {
                val names = question.choiceNames
                AnswerNames(names, answer = names[question.answerIndex], chosen = chosen?.let(names::get).orEmpty())
            }

            is ArcadeQuestion.Grid -> asked.answerNames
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
