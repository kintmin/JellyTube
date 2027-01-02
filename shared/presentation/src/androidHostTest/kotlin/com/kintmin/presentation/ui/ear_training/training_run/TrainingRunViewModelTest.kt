package com.kintmin.presentation.ui.ear_training.training_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.model.MelodyDictationQuestion
import com.kintmin.domain.ear_training.model.PassedTraining
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.domain.ear_training.repository.PassedTrainingRepository
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.bassLineKeys
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.goal
import com.kintmin.domain.ear_training.rule.keysIn
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchTrainingFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.domain.ear_training.usecase.RecordPassedTrainingUseCase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.FakeAnsweredQuestionRepository
import com.kintmin.presentation.ui.ear_training.common.VirtualMelodyPlayer
import com.kintmin.presentation.ui.ear_training.common.question.AnswerIntent
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.MelodyDictationTestIntent
import com.kintmin.presentation.ui.ear_training.training_run.navigation.TrainingRunScreenRoute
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

@OptIn(ExperimentalCoroutinesApi::class)
class TrainingRunViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val melodyPlayer = VirtualMelodyPlayer(dispatcher.scheduler)
    private val questionRepository = FakeAnsweredQuestionRepository(SAVING_MS)
    private val passedRepository = FakePassedTrainingRepository()
    private val earnedBadges = MutableStateFlow(emptyList<EarnedBadge>())
    private val earnedBadgeRepository = mockk<EarnedBadgeRepository> { every { getEarnedBadgeListFlow() } returns earnedBadges }

    private val answered get() = questionRepository.questions.value

    private fun viewModel(
        task: TrainingTask,
        isDaily: Boolean = false,
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): TrainingRunViewModel {
        every { any<SavedStateHandle>().toRoute(TrainingRunScreenRoute::class, any()) } returns
            TrainingRunScreenRoute(task.mode.name, task.lesson.name, (task as? TrainingTask.Pair)?.choices.orEmpty(), isDaily)
        return TrainingRunViewModel(
            savedStateHandle = savedStateHandle,
            melodyPlayer = melodyPlayer,
            playbackController = mockk(relaxed = true),
            fetchTrainingFlowUseCase = FetchTrainingFlowUseCase(questionRepository, passedRepository),
            fetchSeaCreatureGrowthFlowUseCase = FetchSeaCreatureGrowthFlowUseCase(questionRepository),
            fetchNewBadgesFlowUseCase = FetchNewBadgesFlowUseCase(earnedBadgeRepository),
            recordAnsweredQuestionUseCase = RecordAnsweredQuestionUseCase(questionRepository, mockk(relaxed = true)),
            recordPassedTrainingUseCase = RecordPassedTrainingUseCase(passedRepository, mockk(relaxed = true)),
        )
    }

    private val TrainingRunViewModel.state get() = uiState.value
    private val TrainingRunViewModel.phase get() = state.asked.state.phase

    /** 잇달아 누르면 두 번 누른 것으로 걸러진다. 푸는 동안에는 아무 일도 하지 않는 다른 버튼을 사이에 눌러 기다리지 않게 한다. */
    private fun TrainingRunViewModel.proceed() {
        sendIntent(TrainingRunIntent.OnClickRestart)
        sendIntent(TrainingRunIntent.OnClickProceed)
    }

    /** 묻는 방식에 맞게 답을 채운다. */
    private fun TrainingRunViewModel.choose(isCorrect: Boolean) =
        answersOf(state.asked, isCorrect).forEach { sendIntent(TrainingRunIntent.OnAnswer(it)) }

    private fun answersOf(asked: AskedQuestion, isCorrect: Boolean): List<AnswerIntent> = when (asked) {
        is AskedQuestion.Choice -> {
            val question = asked.state.question
            listOf(AnswerIntent.OnClickChoice(question.choiceNames.indices.first { (it == question.answerIndex) == isCorrect }))
        }

        is AskedQuestion.Pitch -> {
            val answer = asked.state.question.answer
            val other = asked.state.test.keysIn(asked.state.question.tonality).first { it !in answer }
            answer.withFirst(other.takeIf { !isCorrect }).map(AnswerIntent::OnClickKey)
        }

        is AskedQuestion.BassLine -> {
            val answer = asked.state.question.answer
            val other = asked.state.question.tonality.bassLineKeys.first { it != answer.first() }
            answer.withFirst(other.takeIf { !isCorrect }).map(AnswerIntent::OnClickKey)
        }

        is AskedQuestion.Progression -> {
            val answer = asked.state.question.answer
            val other = asked.choices.first { it != answer.first() }
            answer.withFirst(other.takeIf { !isCorrect }).map(AnswerIntent::OnClickChord)
        }

        is AskedQuestion.Rhythm -> asked.state.question.answer.drop(if (isCorrect) 0 else 1).map(AnswerIntent::OnClickCell)

        is AskedQuestion.Dictation -> {
            val asking = (asked.state.question.answer - asked.state.question.given.keys).toList()
            val (cell, step) = asking.first()
            val other = MelodyDictationQuestion.STEPS.first { it != step }
            asking.withFirst((cell to other).takeIf { !isCorrect }).map { (cell, step) ->
                AnswerIntent.OnEditMelody(MelodyDictationTestIntent.OnPlaceNote(cell, step))
            }
        }
    }

    private fun <T> Collection<T>.withFirst(other: T?): List<T> = if (other == null) toList() else listOf(other) + drop(1)

    /** 들려주는 것부터 확인까지. 단계가 바뀌는 문제는 눌러야 들려준다. */
    private fun TrainingRunViewModel.answer(isCorrect: Boolean) {
        if (phase == Phase.GRADED) proceed()
        if (phase == Phase.READY) proceed()
        choose(isCorrect)
        proceed()
    }

    private fun TestScope.finish(viewModel: TrainingRunViewModel, vararg answers: Boolean) {
        answers.forEach { viewModel.answer(it) }
        viewModel.proceed()
        advanceUntilIdle()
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
    fun `어느 과에서든 맞힌 답과 틀린 답이 그대로 기록되고, 틀렸을 때만 풀이가 저절로 울린다`() = runTest(dispatcher) {
        EarLesson.entries.forEach { lesson ->
            val viewModel = viewModel(TrainingTask.Lesson(lesson))
            listOf(true, false).forEach { isCorrect ->
                viewModel.answer(isCorrect)

                assertEquals("$lesson 채점", isCorrect, viewModel.state.run.results.last())
                assertEquals("$lesson 풀이", !isCorrect, melodyPlayer.isPlaying)
                advanceUntilIdle()
                val record = answered.last()
                assertEquals("$lesson 기록", isCorrect, record.answer == record.chosen)
                assertEquals(lesson, record.lesson)
                assertEquals(EarTrainingMode.LESSON, record.mode)
                if (record.choices.isNotEmpty()) assertTrue("$lesson", record.choices.containsAll(listOf(record.answer, record.chosen)))
            }
        }
    }

    @Test
    fun `어느 과에서든 확인하기 전에 누른 것은 소리를 내지 않고, 확인한 뒤에 누른 것은 답을 바꾸지 않는다`() = runTest(dispatcher) {
        EarLesson.entries.forEach { lesson ->
            val viewModel = viewModel(TrainingTask.Lesson(lesson))
            viewModel.proceed()
            viewModel.sendIntent(TrainingRunIntent.OnStop)
            viewModel.choose(isCorrect = false)
            assertNull("$lesson", melodyPlayer.playing)

            viewModel.proceed()
            val graded = viewModel.state.asked.answerNames
            viewModel.choose(isCorrect = true)

            assertEquals("$lesson", graded, viewModel.state.asked.answerNames)
        }
    }

    @Test
    fun `새 소리를 둘 중에 고르고 나면 배운 소리를 모두 놓고, 누르기 전에는 들려주지 않는다`() = runTest(dispatcher) {
        val lesson = EarLesson.INTERVAL_FIFTH
        val viewModel = viewModel(TrainingTask.Lesson(lesson))
        val choiceCount = { (viewModel.state.asked as AskedQuestion.Choice).state.question.choiceNames.size }

        repeat(TrainingRun.SHORT_RUN_COUNT) {
            viewModel.answer(isCorrect = true)
            assertEquals(2, choiceCount())
        }
        viewModel.proceed()

        assertEquals(lesson.questions.choiceNames?.size, choiceCount())
        assertEquals(Phase.READY, viewModel.phase)
        assertNull(melodyPlayer.playing)
    }

    @Test
    fun `통과한 것까지 저장된 뒤의 트레이닝으로 결과를 보여 준다`() = runTest(dispatcher) {
        val lesson = EarLesson.RHYTHM_EIGHTH
        val task = TrainingTask.Lesson(lesson)
        val viewModel = viewModel(task)
        repeat(task.goal.required) { viewModel.answer(isCorrect = true) }

        viewModel.proceed()
        assertNull("아직 저장하고 있다", viewModel.state.training)
        advanceUntilIdle()

        assertTrue(lesson in checkNotNull(viewModel.state.training).progresses)
    }

    @Test
    fun `저장하는 사이에 화면을 나가도 답한 것과 통과한 것이 남는다`() = runTest(dispatcher) {
        val task = TrainingTask.Lesson(EarLesson.RHYTHM_EIGHTH)
        val viewModel = viewModel(task)
        repeat(task.goal.required) { viewModel.answer(isCorrect = true) }
        assertTrue("아직 저장하고 있다", passedRepository.passed.value.isEmpty())

        viewModel.viewModelScope.cancel()
        advanceUntilIdle()

        assertEquals(task.goal.required, answered.size)
        assertEquals(task, passedRepository.passed.value.single().task)
    }

    @Test
    fun `하나를 고르는 과에서 틀린 것은 정답과 고른 답을 다시 들을 수 있고 여러 자리를 채우는 과에는 없다`() = runTest(dispatcher) {
        EarLesson.entries.forEach { lesson ->
            val viewModel = viewModel(TrainingTask.Lesson(lesson))
            viewModel.answer(isCorrect = true)
            viewModel.answer(isCorrect = false)

            val misses = viewModel.state.misses
            assertEquals("$lesson", if (lesson.questions.choiceNames == null) 0 else 1, misses.size)
            misses.forEach { assertNotEquals("$lesson", it.answer.sound.score, it.chosen.sound.score) }
            advanceUntilIdle()
        }
    }

    @Test
    fun `오늘의 연습에서 몇 번째인지는 푸는 동안과 앱이 종료됐다 열린 뒤에도 바뀌지 않는다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val task = TrainingTask.Lesson(EarLesson.entries.first())
        val killed = viewModel(task, isDaily = true, savedStateHandle = savedStateHandle)
        assertEquals(DailyOrder(order = 1, count = 1), killed.state.dailyOrder)

        repeat(TrainingRun.SHORT_RUN_COUNT) { killed.answer(isCorrect = false) }
        advanceUntilIdle()

        assertEquals(DailyOrder(order = 1, count = 1), viewModel(task, isDaily = true, savedStateHandle = savedStateHandle).state.dailyOrder)
        assertNull("골라서 한 것", viewModel(task).state.dailyOrder)
    }

    @Test
    fun `기준을 넘지 못하고 끝나면 통과한 기록을 남기지 않는다`() = runTest(dispatcher) {
        val task = TrainingTask.Review(EarLesson.INTERVAL_THIRD)
        val viewModel = viewModel(task)

        finish(viewModel, *BooleanArray(task.goal.limit))

        assertNotNull(viewModel.state.training)
        assertTrue(passedRepository.passed.value.isEmpty())
    }

    @Test
    fun `앱이 종료됐다 열려도 답한 데부터 같은 판으로 잇는다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val task = TrainingTask.Lesson(EarLesson.INTERVAL_FIFTH)
        val killed = viewModel(task, savedStateHandle = savedStateHandle)
        killed.answer(isCorrect = true)
        killed.answer(isCorrect = false)
        advanceUntilIdle()

        val restored = viewModel(task, savedStateHandle = savedStateHandle)
        assertEquals(killed.state.run, restored.state.run)
        assertEquals("맞힌 것을 두 번 세지 않는다", killed.state.growth, restored.state.growth)

        restored.answer(isCorrect = true)
        advanceUntilIdle()
        assertEquals(1, answered.map { it.sessionStartedAtMillis }.distinct().size)
    }

    @Test
    fun `결과를 보다가 앱이 종료됐다 열려도 결과를 보여 주고 통과를 다시 남기지 않는다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val task = TrainingTask.Review(EarLesson.INTERVAL_THIRD)
        val killed = viewModel(task, savedStateHandle = savedStateHandle)
        finish(killed, *BooleanArray(task.goal.limit) { true })

        val restored = viewModel(task, savedStateHandle = savedStateHandle)
        advanceUntilIdle()

        assertEquals(killed.state.training, restored.state.training)
        assertEquals(1, passedRepository.passed.value.size)
    }

    @Test
    fun `한 번 더 하면 새 판으로 기록되고, 바다 생물은 앞 판에서 자란 채로 시작한다`() = runTest(dispatcher) {
        val task = TrainingTask.Review(EarLesson.INTERVAL_THIRD)
        val viewModel = viewModel(task)
        finish(viewModel, *BooleanArray(task.goal.limit) { true })
        val grown = viewModel.state.growth
        // 판을 시작한 때로 판을 가른다. 시계의 눈금이 바뀔 틈을 둔다.
        Thread.sleep(5)

        viewModel.sendIntent(TrainingRunIntent.OnClickRestart)
        assertNull(viewModel.state.training)
        assertNotEquals(SeaCreatureGrowth(), grown)
        assertEquals(grown, viewModel.state.previousGrowth)

        viewModel.answer(isCorrect = true)
        advanceUntilIdle()
        assertEquals(listOf(task.goal.limit, 1), answered.groupBy { it.sessionStartedAtMillis }.map { it.value.size })
    }

    @Test
    fun `끝난 뒤에 들어온 뱃지도 보여 주고, 한 번 더 하는 동안에는 보이지 않는다`() = runTest(dispatcher) {
        val (first, second) = Achievement.PRACTICE_STREAK.levels.map { Badge(Achievement.PRACTICE_STREAK, it) }
        val task = TrainingTask.Review(EarLesson.INTERVAL_THIRD)
        val viewModel = viewModel(task)
        finish(viewModel, *BooleanArray(task.goal.limit) { true })

        earnedBadges.update { it + EarnedBadge(first, Clock.System.now().toEpochMilliseconds()) }
        assertEquals(listOf(first), viewModel.state.newBadges)

        viewModel.sendIntent(TrainingRunIntent.OnClickRestart)
        earnedBadges.update { it + EarnedBadge(second, Clock.System.now().toEpochMilliseconds()) }
        assertEquals(emptyList<Badge>(), viewModel.state.newBadges)
    }

    @Test
    fun `오늘의 연습이면 남은 것으로 잇고, 하나만 골라서 했으면 잇지 않는다`() = runTest(dispatcher) {
        val learned = TrainingTask.Lesson(EarLesson.INTERVAL_THIRD)
        passedRepository.passed.value = listOf(PassedTraining((Clock.System.now() - 2.days).toEpochMilliseconds(), learned))
        val task = TrainingTask.Review(learned.lesson)

        val nextTasks = listOf(true, false).map { isDaily ->
            val viewModel = viewModel(task, isDaily)
            finish(viewModel, *BooleanArray(task.goal.limit) { true })
            viewModel.state.nextTask
        }

        assertEquals(listOf(TrainingTask.Lesson(EarLesson.INTERVAL_FIFTH), null), nextTasks)
    }

    private class FakePassedTrainingRepository : PassedTrainingRepository {
        val passed = MutableStateFlow(emptyList<PassedTraining>())

        override suspend fun insert(passedTraining: PassedTraining): Result<Unit> {
            delay(SAVING_MS)
            passed.update { it + passedTraining }
            return Result.success(Unit)
        }

        override fun getPassedTrainingListFlow(): Flow<List<PassedTraining>> = passed
    }

    private companion object {
        const val SAVING_MS = 100L
    }
}
