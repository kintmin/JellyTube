package com.kintmin.presentation.ui.ear_training.training_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.domain.ear_training.usecase.RecordPassedTrainingUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.common.question.answeredWith
import com.kintmin.presentation.ui.ear_training.common.question.nextAskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.soundOf
import com.kintmin.presentation.ui.ear_training.common.question.updated
import com.kintmin.presentation.ui.ear_training.training_run.navigation.TrainingRunScreenRoute
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrainingRunViewModel(
    private val savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
    private val fetchTrainingFlowUseCase: FetchTrainingFlowUseCase,
    private val fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    private val fetchNewBadgesFlowUseCase: FetchNewBadgesFlowUseCase,
    private val recordAnsweredQuestionUseCase: RecordAnsweredQuestionUseCase,
    private val recordPassedTrainingUseCase: RecordPassedTrainingUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(savedRun())
    val uiState: StateFlow<TrainingRunUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update {
            it.copy(asked = it.asked.updated(sounding = sounding), playingMiss = it.playingMiss.takeIf { sounding != null })
        }
    }

    private var askedAt = TimeSource.Monotonic.markNow()
    private var recording: Job? = null
    private var finishing: Job? = null

    private val intents = Channel<TrainingRunIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        if (_uiState.value.previousGrowth == null) loadBeforeStart()
        if (_uiState.value.run.isOver) finish()
    }

    fun sendIntent(intent: TrainingRunIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: TrainingRunIntent) {
        when (intent) {
            TrainingRunIntent.OnClickProceed -> proceed()
            is TrainingRunIntent.OnClickListen ->
                if (_uiState.value.asked.state.sounding?.part == intent.part) player.stop() else play(intent.part)
            is TrainingRunIntent.OnAnswer -> answer(intent.answer)
            TrainingRunIntent.OnClickRestart -> restart()
            TrainingRunIntent.OnStartGrowing -> _uiState.value.growthTimeline?.let { player.play(it.sound()) }
            is TrainingRunIntent.OnClickMissedSound -> playMiss(intent.sound)
            TrainingRunIntent.OnStop -> player.stop()
        }
    }

    /** 답하기 시작하면 그 답이 섞이는 것을 먼저 읽어 둔다. */
    private fun loadBeforeStart() {
        viewModelScope.launch {
            val growth = fetchSeaCreatureGrowthFlowUseCase().first()
            val dailyOrder = if (_uiState.value.isDaily) {
                fetchTrainingFlowUseCase().first().run { DailyOrder(doneDailyTaskCount + 1, doneDailyTaskCount + dailyTasks.size) }
            } else {
                null
            }
            _uiState.update { it.copy(previousGrowth = growth, dailyOrder = dailyOrder) }
            saveRun()
        }
    }

    private fun proceed() {
        val state = _uiState.value
        if (!state.asked.state.canProceed) return
        when (state.asked.state.phase) {
            Phase.READY -> ask(state.asked)
            Phase.ANSWERING -> grade(state)
            Phase.GRADED -> if (state.run.isOver) finish() else moveOn(state)
        }
    }

    private fun ask(asked: AskedQuestion) {
        _uiState.update { it.copy(asked = asked.updated(phase = Phase.ANSWERING)) }
        askedAt = TimeSource.Monotonic.markNow()
        play(EarTestPart.WHOLE)
    }

    private fun answer(answer: AnswerIntent) {
        val asked = _uiState.value.asked
        if (asked.state.phase == Phase.GRADED) asked.soundOf(answer)?.let(player::play)
        _uiState.update { it.copy(asked = it.asked.answeredWith(answer)) }
    }

    /** 맞힌 문제는 풀이를 저절로 들려주지 않는다. */
    private fun grade(state: TrainingRunUiState) {
        val isCorrect = state.asked.state.isCorrect
        val graded = state.copy(
            run = state.run.answered(isCorrect),
            asked = state.asked.updated(phase = Phase.GRADED),
            misses = state.misses + listOfNotNull(if (isCorrect) null else state.asked.missedSounds(state.run.task.lesson.questions)),
        )
        _uiState.value = graded
        record(graded)
        saveRun()
        if (isCorrect) player.stop() else play(EarTestPart.SOLUTION)
    }

    private fun record(state: TrainingRunUiState) {
        val task = state.run.task
        val names = state.asked.answerNames
        val answeredAtMillis = nowMillis()
        val answered = AnsweredQuestion(
            answeredAtMillis = answeredAtMillis,
            sessionStartedAtMillis = state.startedAtMillis,
            mode = task.mode,
            lesson = task.lesson,
            choices = names.choices,
            answer = names.answer,
            chosen = names.chosen,
            elapsedMillis = askedAt.elapsedNow().inWholeMilliseconds,
        )
        recording = viewModelScope.launch {
            withContext(NonCancellable) {
                recordAnsweredQuestionUseCase(answered)
                if (state.run.isOver && state.run.isPassed) recordPassedTrainingUseCase(PassedTraining(answeredAtMillis, task))
            }
        }
    }

    private fun moveOn(state: TrainingRunUiState) {
        player.stop()
        val asked = nextAskedQuestion(state.run.nextQuestions, previous = state.asked)
        _uiState.update { it.copy(asked = asked, isIntroductory = state.run.isIntroductory) }
        if (!state.run.startsStep) ask(asked)
    }

    private fun finish() {
        player.stop()
        finishing = viewModelScope.launch {
            // 방금 답한 것까지 저장돼야 통과한 것과 남은 연습이 맞다.
            recording?.join()
            val training = fetchTrainingFlowUseCase().first()
            _uiState.update { it.copy(training = training) }
            // 뱃지는 화면 밖에서 따로 남겨, 끝난 뒤에 들어올 수 있다.
            fetchNewBadgesFlowUseCase(_uiState.value.startedAtMillis).collect { badges -> _uiState.update { it.copy(newBadges = badges) } }
        }
    }

    private fun restart() {
        val state = _uiState.value
        if (state.training == null) return
        player.stop()
        finishing?.cancel()
        _uiState.value = TrainingRunUiState(
            run = TrainingRun(state.run.task),
            isDaily = state.isDaily,
            startedAtMillis = nowMillis(),
            previousGrowth = state.growth,
        )
        saveRun()
    }

    private fun playMiss(sound: MissedSound) {
        val isPlaying = _uiState.value.playingMiss == sound
        player.stop()
        if (isPlaying) return
        player.play(EarTestPart.SOLUTION, sound.sound)
        _uiState.update { it.copy(playingMiss = sound) }
    }

    private fun play(part: EarTestPart) = player.play(part, _uiState.value.asked.soundOf(part))

    /** 앱이 종료돼도 이것으로 풀던 것을 잇는다. 시작하기 전의 길이는 다시 읽으면 이번에 맞힌 것이 섞인다. */
    private fun saveRun() {
        val state = _uiState.value
        savedStateHandle[RESULTS] = state.run.results.toBooleanArray()
        savedStateHandle[STARTED_AT] = state.startedAtMillis
        savedStateHandle[PREVIOUS_LENGTH] = state.previousGrowth?.lengthMillimeters
        savedStateHandle[DAILY_ORDER] = state.dailyOrder?.run { intArrayOf(order, count) }
    }

    private fun savedRun(): TrainingRunUiState {
        val route = savedStateHandle.toRoute<TrainingRunScreenRoute>()
        return TrainingRunUiState(
            run = TrainingRun(route.task, savedStateHandle.get<BooleanArray>(RESULTS)?.toList().orEmpty()),
            isDaily = route.isDaily,
            startedAtMillis = savedStateHandle[STARTED_AT] ?: nowMillis(),
            previousGrowth = savedStateHandle.get<Int>(PREVIOUS_LENGTH)?.let(::SeaCreatureGrowth),
            dailyOrder = savedStateHandle.get<IntArray>(DAILY_ORDER)?.let { (order, count) -> DailyOrder(order, count) },
        )
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val RESULTS = "results"
        const val STARTED_AT = "startedAt"
        const val PREVIOUS_LENGTH = "previousLength"
        const val DAILY_ORDER = "dailyOrder"
    }
}
