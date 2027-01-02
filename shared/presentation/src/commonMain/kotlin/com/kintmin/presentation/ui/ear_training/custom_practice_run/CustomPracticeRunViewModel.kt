package com.kintmin.presentation.ui.ear_training.custom_practice_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.usecase.FetchCustomPracticeListFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.presentation.mvi.collectIntents
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.ui.ear_training.common.EarTestPlayer
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent
import com.kintmin.presentation.ui.ear_training.common.question.AnswerNames
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.common.question.answeredWith
import com.kintmin.presentation.ui.ear_training.common.question.nextAskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.soundOf
import com.kintmin.presentation.ui.ear_training.common.question.updated
import com.kintmin.presentation.ui.ear_training.custom_practice_run.CustomPracticeRunUiState.HeardSound
import com.kintmin.presentation.ui.ear_training.custom_practice_run.navigation.CustomPracticeRunScreenRoute
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.TimeSource

class CustomPracticeRunViewModel(
    private val savedStateHandle: SavedStateHandle,
    melodyPlayer: MelodyPlayer,
    playbackController: PlaybackController,
    private val fetchCustomPracticeListFlowUseCase: FetchCustomPracticeListFlowUseCase,
    private val fetchSeaCreatureGrowthFlowUseCase: FetchSeaCreatureGrowthFlowUseCase,
    private val fetchNewBadgesFlowUseCase: FetchNewBadgesFlowUseCase,
    private val recordAnsweredQuestionUseCase: RecordAnsweredQuestionUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CustomPracticeRunUiState?>(null)

    /** null 이면 아직 연습을 읽지 못한 것이다. */
    val uiState: StateFlow<CustomPracticeRunUiState?> = _uiState.asStateFlow()

    private val player = EarTestPlayer(viewModelScope, melodyPlayer, playbackController) { sounding ->
        updateRun { it.copy(asked = it.asked.updated(sounding = sounding)) }
    }

    private var askedAt = TimeSource.Monotonic.markNow()
    private var recording: Job? = null
    private var finishing: Job? = null

    private val intents = Channel<CustomPracticeRunIntent>(Channel.UNLIMITED)

    init {
        intents.collectIntents(viewModelScope, ::handleIntent)
        loadRun()
    }

    fun sendIntent(intent: CustomPracticeRunIntent) {
        intents.trySend(intent)
    }

    private fun handleIntent(intent: CustomPracticeRunIntent) {
        val run = _uiState.value ?: return
        when (intent) {
            CustomPracticeRunIntent.OnClickProceed -> proceed(run)
            is CustomPracticeRunIntent.OnClickListen -> listen(run, intent.part)
            is CustomPracticeRunIntent.OnAnswer -> answer(run, intent.answer)
            CustomPracticeRunIntent.OnClickRestart -> restart(run)
            CustomPracticeRunIntent.OnStartGrowing -> run.growthTimeline?.let { player.play(it.sound()) }
            CustomPracticeRunIntent.OnStop -> interrupt(run)
        }
    }

    private fun loadRun() {
        viewModelScope.launch {
            val createdAtMillis = savedStateHandle.toRoute<CustomPracticeRunScreenRoute>().createdAtMillis
            val practice = fetchCustomPracticeListFlowUseCase()
                .mapNotNull { practices -> practices.find { it.createdAtMillis == createdAtMillis } }
                .first()
            // 시작하기 전의 길이는 다시 읽으면 이번에 맞힌 것이 섞인다.
            val growth = savedStateHandle.get<Int>(PREVIOUS_LENGTH)?.let(::SeaCreatureGrowth) ?: fetchSeaCreatureGrowthFlowUseCase().first()
            val run = CustomPracticeRunUiState(
                practice = practice,
                startedAtMillis = savedStateHandle[STARTED_AT] ?: nowMillis(),
                previousGrowth = growth,
                answers = savedAnswers(),
            )
            _uiState.value = run
            saveRun(run)
            if (run.isOver) finish()
        }
    }

    private fun proceed(run: CustomPracticeRunUiState) {
        if (!run.asked.state.canProceed) return
        when (run.asked.state.phase) {
            Phase.READY -> ask(run.asked)
            Phase.ANSWERING -> grade(run)
            Phase.GRADED -> if (run.isOver) finish() else ask(nextAskedQuestion(run.practice.questions, previous = run.asked))
        }
    }

    private fun ask(asked: AskedQuestion) {
        player.stop()
        updateRun { it.copy(asked = asked.updated(phase = Phase.ANSWERING), listenCount = 0) }
        askedAt = TimeSource.Monotonic.markNow()
        play(EarTestPart.WHOLE)
    }

    private fun listen(run: CustomPracticeRunUiState, part: EarTestPart) {
        when {
            run.asked.state.sounding?.part == part -> player.stop()
            run.listensLeft != 0 -> play(part)
        }
    }

    /** 채점한 뒤에 듣는 것은 횟수에 세지 않는다. */
    private fun play(part: EarTestPart) {
        val asked = _uiState.value?.asked ?: return
        if (asked.state.phase == Phase.ANSWERING) updateRun { it.copy(listenCount = it.listenCount + 1) }
        player.play(part, asked.soundOf(part))
    }

    /** 가려져서 끊긴 것은 들은 횟수에서 뺀다. */
    private fun interrupt(run: CustomPracticeRunUiState) {
        player.stop()
        if (run.asked.state.phase == Phase.ANSWERING && run.asked.state.sounding != null) {
            updateRun { it.copy(listenCount = it.listenCount - 1) }
        }
    }

    private fun answer(run: CustomPracticeRunUiState, answer: AnswerIntent) {
        if (run.asked.state.phase == Phase.GRADED) run.asked.soundOf(answer)?.let(player::play)
        updateRun { it.copy(asked = it.asked.answeredWith(answer)) }
    }

    /** 맞힌 문제는 풀이를 저절로 들려주지 않는다. */
    private fun grade(run: CustomPracticeRunUiState) {
        val names = run.asked.answerNames
        val graded = run.copy(
            answers = run.answers + HeardSound(names.answer, names.chosen),
            asked = run.asked.updated(phase = Phase.GRADED),
        )
        _uiState.value = graded
        record(run, names)
        saveRun(graded)
        if (run.asked.state.isCorrect) player.stop() else play(EarTestPart.SOLUTION)
    }

    private fun record(run: CustomPracticeRunUiState, names: AnswerNames) {
        val answered = AnsweredQuestion(
            answeredAtMillis = nowMillis(),
            sessionStartedAtMillis = run.startedAtMillis,
            mode = EarTrainingMode.CUSTOM_PRACTICE,
            lesson = null,
            soundKind = run.practice.questions.soundKind,
            choices = names.choices,
            answer = names.answer,
            chosen = names.chosen,
            elapsedMillis = askedAt.elapsedNow().inWholeMilliseconds,
        )
        recording = viewModelScope.launch { withContext(NonCancellable) { recordAnsweredQuestionUseCase(answered) } }
    }

    private fun finish() {
        player.stop()
        updateRun { it.copy(isFinished = true) }
        val startedAtMillis = _uiState.value?.startedAtMillis ?: return
        finishing = viewModelScope.launch {
            recording?.join()
            // 뱃지는 화면 밖에서 따로 남겨, 끝난 뒤에 들어올 수 있다.
            fetchNewBadgesFlowUseCase(startedAtMillis).collect { badges -> updateRun { it.copy(newBadges = badges) } }
        }
    }

    private fun restart(run: CustomPracticeRunUiState) {
        if (!run.isFinished) return
        player.stop()
        finishing?.cancel()
        val restarted = CustomPracticeRunUiState(run.practice, startedAtMillis = nowMillis(), previousGrowth = run.growth)
        _uiState.value = restarted
        saveRun(restarted)
    }

    private fun updateRun(transform: (CustomPracticeRunUiState) -> CustomPracticeRunUiState) = _uiState.update { it?.let(transform) }

    /** 앱이 종료돼도 이것으로 풀던 것을 잇는다. */
    private fun saveRun(run: CustomPracticeRunUiState) {
        savedStateHandle[ANSWERS] = run.answers.joinToString(",") { "${it.name} ${it.chosenName}" }
        savedStateHandle[STARTED_AT] = run.startedAtMillis
        savedStateHandle[PREVIOUS_LENGTH] = run.previousGrowth.lengthMillimeters
    }

    private fun savedAnswers(): List<HeardSound> = savedStateHandle.get<String>(ANSWERS).orEmpty()
        .split(",")
        .filter { it.isNotEmpty() }
        .map { answer -> answer.split(" ").let { (name, chosenName) -> HeardSound(name, chosenName) } }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }

    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val ANSWERS = "answers"
        const val STARTED_AT = "startedAt"
        const val PREVIOUS_LENGTH = "previousLength"
    }
}
