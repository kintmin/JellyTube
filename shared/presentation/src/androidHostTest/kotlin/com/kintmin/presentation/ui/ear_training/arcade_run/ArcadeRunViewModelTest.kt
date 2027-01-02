package com.kintmin.presentation.ui.ear_training.arcade_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.AnsweredQuestion
import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.ChoiceAnswer
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.WrongAnswer
import com.kintmin.domain.ear_training.repository.AnsweredQuestionRepository
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.domain.ear_training.rule.ArcadeRun
import com.kintmin.domain.ear_training.rule.soundOfChoice
import com.kintmin.domain.ear_training.usecase.FetchArcadeBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.port.playback.MelodyPlayer
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunUiState.Phase
import com.kintmin.presentation.ui.ear_training.arcade_run.navigation.ArcadeRunScreenRoute
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class ArcadeRunViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val played = mutableListOf<MelodyScore>()
    private var started: MelodyScore? = null
    private var startedAt = 0L
    private val positionMs: Long get() = dispatcher.scheduler.currentTime - startedAt
    private val playing: MelodyScore? get() = started?.takeIf { positionMs < it.endMs }
    private val melodyPlayer = mockk<MelodyPlayer>(relaxed = true) {
        every { isPlaying } answers { playing != null }
        every { currentPositionMs } answers { positionMs }
        every { play(any(), any(), any()) } answers {
            started = firstArg()
            played += firstArg<MelodyScore>()
            startedAt = dispatcher.scheduler.currentTime
        }
        every { pause() } answers { started = null }
    }
    private val repository = FakeAnsweredQuestionRepository()
    private val earnedBadges = MutableStateFlow(emptyList<EarnedBadge>())
    private val earnedBadgeRepository = mockk<EarnedBadgeRepository> { every { getEarnedBadgeListFlow() } returns earnedBadges }

    private fun viewModel(game: ArcadeGame? = null, savedStateHandle: SavedStateHandle = SavedStateHandle()): ArcadeRunViewModel {
        every { any<SavedStateHandle>().toRoute(ArcadeRunScreenRoute::class, any()) } returns ArcadeRunScreenRoute(game?.name)
        return ArcadeRunViewModel(
            savedStateHandle = savedStateHandle,
            melodyPlayer = melodyPlayer,
            playbackController = mockk(relaxed = true),
            fetchArcadeBestFlowUseCase = FetchArcadeBestFlowUseCase(repository),
            fetchSeaCreatureGrowthFlowUseCase = FetchSeaCreatureGrowthFlowUseCase(repository),
            fetchNewBadgesFlowUseCase = FetchNewBadgesFlowUseCase(earnedBadgeRepository),
            recordAnsweredQuestionUseCase = RecordAnsweredQuestionUseCase(repository, mockk(relaxed = true)),
        )
    }

    private val ArcadeRunViewModel.state get() = uiState.value

    /** 소개와 풀이를 다 듣고 다음에 답할 문제가 다 울릴 때까지 기다린다. */
    private fun TestScope.listenThrough() = advanceUntilIdle()

    private val ArcadeRunViewModel.choice get() = (state.question as ArcadeQuestion.Choice).question

    private fun ArcadeRunViewModel.answer(isCorrect: Boolean) = when (val asked = state.question) {
        is ArcadeQuestion.Choice -> {
            val answer = asked.question.answerIndex
            val wrong = asked.question.choiceNames.indices.first { it != answer }
            sendIntent(ArcadeRunIntent.OnClickChoice(if (isCorrect) answer else wrong))
        }

        is ArcadeQuestion.Grid -> {
            asked.asked.state.question.answer.drop(if (isCorrect) 0 else 1).forEach { sendIntent(ArcadeRunIntent.OnClickCell(it)) }
            sendIntent(ArcadeRunIntent.OnClickConfirm)
        }
    }

    private fun TestScope.answerThrough(viewModel: ArcadeRunViewModel, vararg answers: Boolean) = answers.forEach {
        viewModel.answer(it)
        listenThrough()
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        mockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    @Test
    fun `둘 가운데 고르는 스테이지마다 두 소리를 먼저 들려준다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        val introduced = mutableListOf<Pair<ArcadeStage, Int>>()
        backgroundScope.launch {
            viewModel.uiState.collect { state ->
                if (state.phase == Phase.INTRO) state.playedChoice?.let { introduced += state.stage to it }
            }
        }
        listenThrough()

        val stages = viewModel.state.run.stages
        answerThrough(viewModel, *BooleanArray(stages.size * ArcadeRun.QUESTIONS_PER_STAGE) { true })

        val compared = stages.filter { it.game !in setOf(ArcadeGame.PITCH, ArcadeGame.DRUM_RHYTHM, ArcadeGame.MELODY_RHYTHM) }
        assertEquals(compared.flatMap { listOf(it to 0, it to 1) }, introduced.distinct())
    }

    @Test
    fun `견줄 소리를 들려주기 시작하면 문제가 나올 때까지 어느 쪽인지 알리는 글이 사라지지 않는다`() = runTest(dispatcher) {
        val viewModel = viewModel(ArcadeGame.CADENCE)
        val introduced = mutableListOf<Int?>()
        backgroundScope.launch {
            viewModel.uiState.collect { state -> if (state.phase == Phase.INTRO) introduced += state.playedChoice }
        }

        listenThrough()

        assertEquals(listOf(0, 1), introduced.dropWhile { it == null }.distinct())
    }

    @Test
    fun `음을 묻는 문제는 으뜸음의 높이가 그대로여도 매번 으뜸음부터 들려준다`() = runTest(dispatcher) {
        val viewModel = viewModel(ArcadeGame.PITCH)
        val steps = mutableMapOf<Int, Set<EarTestStep?>>()
        backgroundScope.launch {
            viewModel.uiState.collect { state ->
                val number = state.run.answeredCount
                if (state.phase == Phase.ASKING) steps[number] = steps[number].orEmpty() + state.sounding?.step
            }
        }
        listenThrough()
        answerThrough(viewModel, true, true)

        assertEquals(3, steps.size)
        steps.values.forEach { assertTrue("$it", it.containsAll(listOf(EarTestStep.TonicChords, EarTestStep.Tonic, EarTestStep.Asked))) }
    }

    @Test
    fun `리듬은 칸을 채우고 확인해야 답이 되고 채운 칸이 기록에 남는다`() = runTest(dispatcher) {
        val viewModel = viewModel(ArcadeGame.DRUM_RHYTHM)
        listenThrough()
        val asked = (viewModel.state.question as ArcadeQuestion.Grid).asked.state.question

        viewModel.sendIntent(ArcadeRunIntent.OnClickConfirm)
        asked.answer.forEach { viewModel.sendIntent(ArcadeRunIntent.OnClickCell(it)) }
        assertEquals(Phase.ASKING, viewModel.state.phase)
        assertTrue("채우지 않았거나 확인하지 않았다", repository.answered.isEmpty())

        viewModel.sendIntent(ArcadeRunIntent.OnClickConfirm)
        val answered = repository.answered.single()
        assertEquals(1, viewModel.state.run.hitCount)
        assertEquals(EarLesson.RHYTHM_EIGHTH, answered.lesson)
        assertEquals(answered.answer, answered.chosen)
        assertTrue(answered.choices.isEmpty())
    }

    @Test
    fun `맞히면 누르지 않아도 다음 문제로 간다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        listenThrough()
        val first = viewModel.state.question

        viewModel.answer(isCorrect = true)
        assertEquals(Phase.GRADED, viewModel.state.phase)
        listenThrough()

        assertEquals(Phase.ASKING, viewModel.state.phase)
        assertNotEquals(first, viewModel.state.question)
        assertEquals(1, viewModel.state.run.hitCount)
        assertNull((viewModel.state.question as ArcadeQuestion.Choice).chosen)
    }

    @Test
    fun `틀리면 고른 소리와 정답을 이어 들려준 뒤에 다음 문제로 간다`() = runTest(dispatcher) {
        val viewModel = viewModel(ArcadeGame.CHORD_KIND)
        listenThrough()
        val missed = viewModel.choice
        played.clear()

        answerThrough(viewModel, false)

        val chosen = missed.choiceNames.indices.first { it != missed.answerIndex }
        assertEquals(listOf(chosen, missed.answerIndex).map { missed.soundOfChoice(it).score }, played.take(2))
        assertEquals(Phase.ASKING, viewModel.state.phase)
        assertNotEquals(missed, viewModel.choice)
    }

    @Test
    fun `세 번 틀리면 끝나고 더는 소리가 나지 않는다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        listenThrough()

        answerThrough(viewModel, false, true, false, false)

        assertEquals(Phase.OVER, viewModel.state.phase)
        assertNull(playing)
    }

    @Test
    fun `끝난 판에서는 틀린 문제마다 정답과 고른 답을 그때의 높이로 다시 듣는다`() = runTest(dispatcher) {
        val viewModel = viewModel(ArcadeGame.CHORD_KIND)
        listenThrough()
        val missed = List(ArcadeRun.LIVES) { viewModel.choice.also { answerThrough(viewModel, false) } }

        assertEquals(
            missed.map { question -> listOf(question.answerIndex, 1 - question.answerIndex).map(question::soundOfChoice) },
            viewModel.state.misses.map { listOf(it.sounds.answer.sound, it.sounds.chosen.sound) },
        )
        val sound = viewModel.state.misses.first().sounds.chosen
        viewModel.sendIntent(ArcadeRunIntent.OnClickMissedSound(sound))
        assertEquals(sound.sound.score, playing)
        assertEquals(sound, viewModel.state.playingMiss)
        viewModel.sendIntent(ArcadeRunIntent.OnPause)
        assertNull("화면이 가려졌다", playing)
        assertNull(viewModel.state.playingMiss)
    }

    @Test
    fun `어느 게임에서 틀려도 정답과 고른 답이 다르게 들린다`() = runTest(dispatcher) {
        ArcadeGame.entries.forEach { game ->
            val viewModel = viewModel(game)
            listenThrough()

            answerThrough(viewModel, false)

            val sounds = viewModel.state.misses.single().sounds
            assertNotEquals("$game", sounds.answer.sound.score, sounds.chosen.sound.score)
            assertNotEquals("$game", sounds.answer.text, sounds.chosen.text)
        }
    }

    @Test
    fun `다시 한 판은 처음부터 시작하고 다른 판으로 기록된다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        listenThrough()
        answerThrough(viewModel, true, false, false, false)
        val stages = viewModel.state.run.stages
        // 판을 시작한 때로 판을 가른다. 시계의 눈금이 바뀔 틈을 둔다.
        Thread.sleep(5)

        viewModel.sendIntent(ArcadeRunIntent.OnClickRestart)
        listenThrough()
        answerThrough(viewModel, true)

        assertEquals(1, viewModel.state.run.hitCount)
        assertEquals(0, viewModel.state.run.missCount)
        assertNotEquals("차례를 다시 섞는다", stages, viewModel.state.run.stages)
        assertEquals(listOf(4, 1), repository.answered.groupBy { it.sessionStartedAtMillis }.map { it.value.size })
    }

    @Test
    fun `답할 때마다 무엇을 듣고 무엇을 골랐는지 남긴다`() = runTest(dispatcher) {
        val viewModel = viewModel(ArcadeGame.INTERVAL)
        listenThrough()
        val stage = viewModel.state.stage
        val asked = viewModel.choice

        viewModel.answer(isCorrect = false)

        val answered = repository.answered.single()
        val names = asked.choiceNames
        assertEquals(EarTrainingMode.ARCADE_GAME, answered.mode)
        assertEquals(stage.lesson, answered.lesson)
        assertEquals(names, answered.choices)
        assertEquals(names[asked.answerIndex], answered.answer)
        assertEquals(names.first { it != answered.answer }, answered.chosen)
    }

    @Test
    fun `저장하는 사이에 화면을 나가도 답한 것이 남는다`() = runTest(dispatcher) {
        repository.savingMillis = 100
        val viewModel = viewModel()
        listenThrough()
        viewModel.answer(isCorrect = true)
        assertTrue("아직 저장하고 있다", repository.answered.isEmpty())

        viewModel.viewModelScope.cancel()
        advanceUntilIdle()

        assertEquals(1, repository.answered.size)
    }

    @Test
    fun `소개와 풀이가 울리는 동안 누른 것은 답이 되지 않는다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.answer(isCorrect = true)
        assertEquals(Phase.INTRO, viewModel.state.phase)

        listenThrough()
        viewModel.answer(isCorrect = false)
        viewModel.answer(isCorrect = true)

        assertEquals(1, repository.answered.size)
        assertEquals(1, viewModel.state.run.answeredCount)
    }

    @Test
    fun `소개를 건너뛰면 바로 문제를 묻는다`() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.sendIntent(ArcadeRunIntent.OnClickSkip)

        assertEquals(Phase.ASKING, viewModel.state.phase)
    }

    @Test
    fun `멈추면 소리가 그치고 답할 수 없고, 이어 하면 같은 문제를 다시 들려준다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        listenThrough()
        val question = viewModel.state.question

        viewModel.sendIntent(ArcadeRunIntent.OnPause)
        viewModel.answer(isCorrect = true)
        listenThrough()
        assertNull(playing)
        assertTrue(repository.answered.isEmpty())

        viewModel.sendIntent(ArcadeRunIntent.OnResume)
        assertTrue(playing != null)
        assertEquals(question, viewModel.state.question)
        assertEquals(Phase.ASKING, viewModel.state.phase)
    }

    @Test
    fun `멈춘 동안에는 다음 문제로 넘어가지 않는다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        listenThrough()
        viewModel.answer(isCorrect = true)

        viewModel.sendIntent(ArcadeRunIntent.OnPause)
        listenThrough()
        assertEquals(Phase.GRADED, viewModel.state.phase)

        viewModel.sendIntent(ArcadeRunIntent.OnResume)
        listenThrough()
        assertEquals(Phase.ASKING, viewModel.state.phase)
    }

    @Test
    fun `그만하고 나가면 다이얼로그가 닫히면서 온 이어 하기에도 소리가 나지 않는다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        listenThrough()
        viewModel.sendIntent(ArcadeRunIntent.OnPause)

        viewModel.sendIntent(ArcadeRunIntent.OnQuit)
        viewModel.sendIntent(ArcadeRunIntent.OnResume)

        assertNull(playing)
    }

    @Test
    fun `가려진 동안 앱이 종료돼도 하던 판을 멈춘 채로 잇는다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val killed = viewModel(savedStateHandle = savedStateHandle)
        listenThrough()
        answerThrough(killed, true, true, false)
        killed.sendIntent(ArcadeRunIntent.OnPause)
        played.clear()

        val restored = viewModel(savedStateHandle = savedStateHandle)
        listenThrough()
        assertTrue(restored.state.isPaused)
        assertTrue(played.isEmpty())
        assertEquals(killed.state.run, restored.state.run)

        restored.sendIntent(ArcadeRunIntent.OnResume)
        listenThrough()
        answerThrough(restored, true)
        assertEquals("같은 판으로 기록된다", 1, repository.answered.map { it.sessionStartedAtMillis }.distinct().size)
    }

    @Test
    fun `스테이지를 섞어 낼 때는 다시 들을 수 없다`() = runTest(dispatcher) {
        val viewModel = viewModel(ArcadeGame.MELODY_CHORD)
        listenThrough()
        assertTrue(viewModel.state.canListenAgain)

        val questionCount = viewModel.state.run.stages.size * ArcadeRun.QUESTIONS_PER_STAGE
        answerThrough(viewModel, *BooleanArray(questionCount) { true })
        played.clear()
        viewModel.sendIntent(ArcadeRunIntent.OnClickListenAgain)

        assertFalse(viewModel.state.canListenAgain)
        assertTrue(played.isEmpty())
    }

    @Test
    fun `이 판을 시작하기 전의 기록보다 깊이 내려가야 새 기록이다`() = runTest(dispatcher) {
        repository.sessions = listOf(mixSession(correctCount = 1))
        val viewModel = viewModel()
        listenThrough()

        answerThrough(viewModel, true)
        assertFalse(viewModel.state.isNewBest)
        answerThrough(viewModel, true)
        assertTrue(viewModel.state.isNewBest)

        answerThrough(viewModel, false, false, false)
        viewModel.sendIntent(ArcadeRunIntent.OnClickRestart)
        listenThrough()
        answerThrough(viewModel, true, true)
        assertFalse("앞 판의 기록도 견준다", viewModel.state.isNewBest)
    }

    @Test
    fun `앱이 종료됐다 이어진 판도 시작하기 전의 기록에서 센다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val killed = viewModel(savedStateHandle = savedStateHandle)
        listenThrough()
        answerThrough(killed, true, true)
        killed.sendIntent(ArcadeRunIntent.OnPause)
        // 답할 때마다 기록되므로, 다시 읽으면 이 판에서 맞힌 것이 이미 들어 있다.
        repository.sessions = listOf(mixSession(correctCount = 2))

        val restored = viewModel(savedStateHandle = savedStateHandle)

        assertEquals(killed.state.growth, restored.state.growth)
        assertTrue(restored.state.isNewBest)
    }

    @Test
    fun `다시 한 판은 바다 생물이 앞 판에서 자란 채로 시작한다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        listenThrough()
        answerThrough(viewModel, true, false, false, false)
        val grown = viewModel.state.growth

        viewModel.sendIntent(ArcadeRunIntent.OnClickRestart)

        assertNotEquals(SeaCreatureGrowth(), grown)
        assertEquals(grown, viewModel.state.previousGrowth)
    }

    @Test
    fun `판이 끝나고 들어온 뱃지도 보여 주고, 앞 판까지 받은 것은 보이지 않는다`() = runTest(dispatcher) {
        val (earlier, earned, later) = Achievement.ARCADE_DEPTH.levels.map { Badge(Achievement.ARCADE_DEPTH, it) }
        earnedBadges.value = listOf(EarnedBadge(earlier, earnedAtMillis = 0))
        val viewModel = viewModel()
        listenThrough()
        answerThrough(viewModel, false, false, false)
        assertEquals(emptyList<Badge>(), viewModel.state.newBadges)

        earnedBadges.update { it + EarnedBadge(earned, Clock.System.now().toEpochMilliseconds()) }
        assertEquals(listOf(earned), viewModel.state.newBadges)

        viewModel.sendIntent(ArcadeRunIntent.OnClickRestart)
        earnedBadges.update { it + EarnedBadge(later, Clock.System.now().toEpochMilliseconds()) }
        assertEquals("하고 있는 판에는 보이지 않는다", emptyList<Badge>(), viewModel.state.newBadges)
    }

    private fun mixSession(correctCount: Int) = AnsweredSession(
        startedAtMillis = 0,
        mode = EarTrainingMode.ARCADE_MIX,
        lesson = ArcadeRunUiState.of(null).stage.lesson,
        questionCount = correctCount,
        correctCount = correctCount,
    )

    private class FakeAnsweredQuestionRepository : AnsweredQuestionRepository {
        val answered: List<AnsweredQuestion> get() = questions.value
        var sessions: List<AnsweredSession> = emptyList()
        var savingMillis = 0L
        private val questions = MutableStateFlow(emptyList<AnsweredQuestion>())

        override suspend fun insert(question: AnsweredQuestion): Result<Unit> {
            delay(savingMillis)
            questions.update { it + question }
            return Result.success(Unit)
        }

        override fun getAnsweredSessionListFlow(): Flow<List<AnsweredSession>> = questions.map { sessions }

        override fun getWrongAnswerListFlow(): Flow<List<WrongAnswer>> = emptyFlow()

        override fun getLongestHitStreakFlow(modes: Set<EarTrainingMode>): Flow<Int> = flowOf(0)

        override fun getChoiceAnswerListFlow(sinceMillis: Long): Flow<List<ChoiceAnswer>> = emptyFlow()
    }
}
