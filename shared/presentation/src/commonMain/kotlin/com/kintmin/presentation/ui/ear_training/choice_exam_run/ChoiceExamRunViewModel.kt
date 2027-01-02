package com.kintmin.presentation.ui.ear_training.choice_exam_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.usecase.FetchChoiceExamBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.choice_exam_run.navigation.ChoiceExamRunScreenRoute
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.common.question.answeredWith
import com.kintmin.presentation.ui.ear_training.common.question.soundOf
import com.kintmin.presentation.ui.ear_training.common.question.updated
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
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.TimeSource

class ChoiceExamRunViewModel(
    private val savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
    private val fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    private val fetchChoiceExamBestFlowUseCase: FetchChoiceExamBestFlowUseCase,
    private val fetchNewBadgesFlowUseCase: FetchNewBadgesFlowUseCase,
    private val recordAnsweredQuestionUseCase: RecordAnsweredQuestionUseCase,
) : ViewModel() {

    private val stage = savedStateHandle.toRoute<ChoiceExamRunScreenRoute>().stage
    private var seed = savedStateHandle[SEED] ?: Random.nextInt()

    private val _uiState = MutableStateFlow(savedRun())
    val uiState: StateFlow<ChoiceExamRunUiState> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        _uiState.update { state ->
            if (state.isFinished) {
                state.copy(replayed = state.replayed.takeIf { sounding != null })
            } else {
                state.withCurrent { it.copy(asked = it.asked.updated(sounding = sounding)) }
            }
        }
    }

    private var askedAt = TimeSource.Monotonic.markNow()
    private var recording: Job? = null
    private var finishing: Job? = null

    private val intents = Channel<ChoiceExamRunIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        saveRun()
        if (_uiState.value.previousGrowth == null) loadPreviousRecord()
        if (_uiState.value.isFinished) finish()
    }

    fun sendIntent(intent: ChoiceExamRunIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: ChoiceExamRunIntent) {
        val state = _uiState.value
        when (intent) {
            ChoiceExamRunIntent.OnStartGrowing -> state.growthTimeline?.let { player.play(it.sound()) }
            is ChoiceExamRunIntent.OnClickReplay -> if (state.isFinished) replay(state, intent.index)
            ChoiceExamRunIntent.OnClickRestart -> if (state.isFinished) restart(state)
            ChoiceExamRunIntent.OnClickProceed -> if (!state.isFinished) proceed(state)
            is ChoiceExamRunIntent.OnAnswer -> if (!state.isFinished) {
                _uiState.update { it.withCurrent { question -> question.copy(asked = question.asked.answeredWith(intent.answer)) } }
            }

            ChoiceExamRunIntent.OnStop -> interrupt(state)
        }
    }

    private fun loadPreviousRecord() {
        viewModelScope.launch {
            val growth = fetchSeaCreatureGrowthFlowUseCase().first()
            val best = fetchChoiceExamBestFlowUseCase().first()[stage] ?: 0
            _uiState.update { it.copy(previousGrowth = growth, previousBest = best) }
            saveRun()
        }
    }

    private fun proceed(state: ChoiceExamRunUiState) {
        if (!state.current.asked.state.canProceed) return
        if (state.current.asked.state.phase == Phase.READY) ask() else submit(state)
    }

    private fun ask() {
        _uiState.update { state -> state.withCurrent { it.copy(asked = it.asked.updated(phase = Phase.ANSWERING)) } }
        askedAt = TimeSource.Monotonic.markNow()
        player.play(EarTestPart.WHOLE, _uiState.value.current.asked.soundOf(EarTestPart.WHOLE))
    }

    /** 맞고 틀린 것을 알리지 않고 바로 다음 문제를 들려준다. */
    private fun submit(state: ChoiceExamRunUiState) {
        player.stop()
        record(state)
        _uiState.update { it.copy(answeredCount = it.answeredCount + 1) }
        saveRun()
        val next = _uiState.value
        when {
            next.isFinished -> finish()
            !next.startsKind -> ask()
        }
    }

    private fun record(state: ChoiceExamRunUiState) {
        val names = state.current.asked.answerNames
        val answered = AnsweredQuestion(
            answeredAtMillis = nowMillis(),
            sessionStartedAtMillis = state.startedAtMillis,
            mode = EarTrainingMode.CHOICE_EXAM,
            lesson = state.current.lesson,
            choices = names.choices,
            answer = names.answer,
            chosen = names.chosen,
            elapsedMillis = askedAt.elapsedNow().inWholeMilliseconds,
        )
        recording = viewModelScope.launch { withContext(NonCancellable) { recordAnsweredQuestionUseCase(answered) } }
    }

    /** 듣다가 끊긴 문제는 고른 것까지 비우고 처음부터 다시 들려준다. */
    private fun interrupt(state: ChoiceExamRunUiState) {
        player.stop()
        if (state.isFinished || state.current.asked.state.sounding == null) return
        _uiState.update { it.withCurrent { _ -> examQuestionsOf(stage, seed)[it.answeredCount] } }
    }

    private fun finish() {
        finishing = viewModelScope.launch {
            recording?.join()
            // 뱃지는 화면 밖에서 따로 남겨, 끝난 뒤에 들어올 수 있다.
            fetchNewBadgesFlowUseCase(_uiState.value.startedAtMillis).collect { badges -> _uiState.update { it.copy(newBadges = badges) } }
        }
    }

    private fun replay(state: ChoiceExamRunUiState, index: Int) {
        if (state.replayed == index) {
            player.stop()
            return
        }
        player.play(EarTestPart.SOLUTION, state.questions[index].asked.soundOf(EarTestPart.SOLUTION))
        _uiState.update { it.copy(replayed = index) }
    }

    private fun restart(state: ChoiceExamRunUiState) {
        player.stop()
        finishing?.cancel()
        seed = Random.nextInt()
        _uiState.value = ChoiceExamRunUiState(
            stage = stage,
            questions = examQuestionsOf(stage, seed),
            startedAtMillis = nowMillis(),
            previousGrowth = state.growth,
            previousBest = maxOf(state.previousBest, state.score),
        )
        saveRun()
    }

    /** 앱이 종료돼도 이것으로 같은 시험을 잇는다. 시작하기 전의 기록은 다시 읽으면 이번 것이 섞인다. */
    private fun saveRun() {
        val state = _uiState.value
        savedStateHandle[SEED] = seed
        savedStateHandle[ANSWERS] = state.questions.take(state.answeredCount).map { it.chosenNumber }.toIntArray()
        savedStateHandle[STARTED_AT] = state.startedAtMillis
        savedStateHandle[PREVIOUS_LENGTH] = state.previousGrowth?.lengthMillimeters
        savedStateHandle[PREVIOUS_BEST] = state.previousBest
    }

    private fun savedRun(): ChoiceExamRunUiState {
        val answers = savedStateHandle.get<IntArray>(ANSWERS)?.toList().orEmpty()
        return ChoiceExamRunUiState(
            stage = stage,
            questions = examQuestionsOf(stage, seed).mapIndexed { index, question ->
                answers.getOrNull(index)?.let(question::answeredWith) ?: question
            },
            startedAtMillis = savedStateHandle[STARTED_AT] ?: nowMillis(),
            answeredCount = answers.size,
            previousGrowth = savedStateHandle.get<Int>(PREVIOUS_LENGTH)?.let(::SeaCreatureGrowth),
            previousBest = savedStateHandle[PREVIOUS_BEST] ?: 0,
        )
    }

    private fun ChoiceExamRunUiState.withCurrent(transform: (ExamQuestion) -> ExamQuestion): ChoiceExamRunUiState =
        copy(questions = questions.mapIndexed { index, question -> if (index == answeredCount) transform(question) else question })

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val SEED = "seed"
        const val ANSWERS = "answers"
        const val STARTED_AT = "startedAt"
        const val PREVIOUS_LENGTH = "previousLength"
        const val PREVIOUS_BEST = "previousBest"
    }
}
