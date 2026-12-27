package com.kintmin.presentation.ui.ear_training.choice_exam_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.domain.ear_training.rule.CHOICE_EXAM_STAGES
import com.kintmin.domain.ear_training.rule.choiceExamLessonsOf
import com.kintmin.domain.ear_training.usecase.FetchChoiceExamBestFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.presentation.ui.ear_training.choice_exam_run.navigation.ChoiceExamRunScreenRoute
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.FakeAnsweredQuestionRepository
import com.kintmin.presentation.ui.ear_training.common.VirtualMelodyPlayer
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.common.question.pickOneAnswer
import com.kintmin.presentation.ui.ear_training.common.question.soundOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class ChoiceExamRunViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val melodyPlayer = VirtualMelodyPlayer(dispatcher.scheduler)
    private val questionRepository = FakeAnsweredQuestionRepository(savingMillis = 100)
    private val fetchBests = FetchChoiceExamBestFlowUseCase(questionRepository)
    private val earnedBadges = MutableStateFlow(emptyList<EarnedBadge>())
    private val earnedBadgeRepository = mockk<EarnedBadgeRepository> { every { getEarnedBadgeListFlow() } returns earnedBadges }

    private val answered get() = questionRepository.questions.value

    private fun viewModel(stage: Int = 1, savedStateHandle: SavedStateHandle = SavedStateHandle()): ChoiceExamRunViewModel {
        every { any<SavedStateHandle>().toRoute(ChoiceExamRunScreenRoute::class, any()) } returns ChoiceExamRunScreenRoute(stage)
        return ChoiceExamRunViewModel(
            savedStateHandle = savedStateHandle,
            melodyPlayer = melodyPlayer,
            playbackController = mockk(relaxed = true),
            fetchSeaCreatureGrowthFlowUseCase = FetchSeaCreatureGrowthFlowUseCase(questionRepository),
            fetchChoiceExamBestFlowUseCase = fetchBests,
            fetchNewBadgesFlowUseCase = FetchNewBadgesFlowUseCase(earnedBadgeRepository),
            recordAnsweredQuestionUseCase = RecordAnsweredQuestionUseCase(questionRepository, mockk(relaxed = true)),
        )
    }

    private val ChoiceExamRunViewModel.state get() = uiState.value
    private val ChoiceExamRunViewModel.asked get() = state.current.asked

    /** 잇달아 누르면 두 번 누른 것으로 걸러진다. 푸는 동안에는 아무 일도 하지 않는 다른 버튼을 사이에 눌러 기다리지 않게 한다. */
    private fun ChoiceExamRunViewModel.proceed() {
        sendIntent(ChoiceExamRunIntent.OnClickRestart)
        sendIntent(ChoiceExamRunIntent.OnClickProceed)
    }

    private fun ChoiceExamRunViewModel.choose(isCorrect: Boolean) = sendIntent(ChoiceExamRunIntent.OnAnswer(asked.pickOneAnswer(isCorrect)))

    /** 들려주는 것부터 답하고 넘어가는 것까지. 묻는 종류가 바뀐 문제는 눌러야 들려준다. */
    private fun ChoiceExamRunViewModel.answer(isCorrect: Boolean) {
        if (asked.state.phase == Phase.READY) proceed()
        choose(isCorrect)
        proceed()
    }

    /** 네 문제에 하나씩 틀리며 끝까지 푼다. */
    private fun TestScope.finish(viewModel: ChoiceExamRunViewModel) {
        while (!viewModel.state.isFinished) viewModel.answer(isCorrect = viewModel.state.answeredCount % 4 != 0)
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
    fun `어느 단계든 답한 것이 그 문제를 낸 과로 남고, 화면의 점수가 그 단계의 최고 점수가 된다`() = runTest(dispatcher) {
        CHOICE_EXAM_STAGES.forEach { stage ->
            // 판을 시작한 때로 판을 가른다. 시계의 눈금이 바뀔 틈을 둔다.
            Thread.sleep(5)
            val viewModel = viewModel(stage)
            val lessons = choiceExamLessonsOf(stage)

            finish(viewModel)

            val records = answered.takeLast(lessons.size)
            assertEquals(lessons, records.map { it.lesson })
            assertEquals(lessons.indices.map { it % 4 != 0 }, records.map { it.answer == it.chosen })
            assertTrue(records.all { it.mode == EarTrainingMode.CHOICE_EXAM })
            assertEquals(fetchBests().first()[stage], viewModel.state.score)
        }
    }

    @Test
    fun `답하면 맞았는지 알리지 않고 다음 문제를 들려주되, 묻는 종류가 바뀌면 누를 때까지 기다린다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.answer(isCorrect = false)

        choiceExamLessonsOf(1).zipWithNext().forEach { (answeredLesson, next) ->
            assertEquals(EarTestPart.WHOLE.takeIf { answeredLesson == next }, viewModel.asked.state.sounding?.part)
            assertTrue(viewModel.state.questions.none { it.asked.state.phase == Phase.GRADED })
            viewModel.answer(isCorrect = false)
        }
    }

    @Test
    fun `들려주는 도중에 가려지면 고른 답을 비우고 같은 문제를 처음부터 들려준다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.answer(isCorrect = true)
        val heard = checkNotNull(melodyPlayer.playing)
        viewModel.choose(isCorrect = true)

        viewModel.sendIntent(ChoiceExamRunIntent.OnStop)
        assertNull(melodyPlayer.playing)

        viewModel.proceed()
        assertEquals(heard, melodyPlayer.playing)
        assertEquals("", viewModel.asked.answerNames.chosen)
    }

    @Test
    fun `다 들려준 뒤에 가려지면 고른 답이 남아 그대로 넘어간다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.proceed()
        advanceUntilIdle()
        viewModel.choose(isCorrect = true)

        viewModel.sendIntent(ChoiceExamRunIntent.OnStop)
        viewModel.proceed()

        assertEquals(1, viewModel.state.answeredCount)
    }

    @Test
    fun `저장하는 사이에 화면을 나가도 답한 것이 남는다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.answer(isCorrect = true)
        assertTrue("아직 저장하고 있다", answered.isEmpty())

        viewModel.viewModelScope.cancel()
        advanceUntilIdle()

        assertEquals(1, answered.size)
    }

    @Test
    fun `앱이 종료됐다 열려도 같은 문제를 답한 데부터 잇고, 앞서 맞힌 것을 두 번 세지 않는다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val killed = viewModel(savedStateHandle = savedStateHandle)
        repeat(8) { killed.answer(isCorrect = it % 3 != 0) }
        advanceUntilIdle()

        val restored = viewModel(savedStateHandle = savedStateHandle)
        assertEquals(killed.sounds, restored.sounds)
        assertEquals(killed.state.answeredCount, restored.state.answeredCount)
        assertEquals(killed.state.correctCount, restored.state.correctCount)
        assertEquals(killed.state.growth, restored.state.growth)

        restored.answer(isCorrect = true)
        advanceUntilIdle()
        assertEquals(1, answered.map { it.sessionStartedAtMillis }.distinct().size)
    }

    private val ChoiceExamRunViewModel.sounds get() = state.questions.map { it.asked.soundOf(EarTestPart.WHOLE) }

    @Test
    fun `어느 단계든 결과를 보다가 앱이 종료됐다 열려도 고른 답과 점수가 그대로다`() = runTest(dispatcher) {
        CHOICE_EXAM_STAGES.forEach { stage ->
            val savedStateHandle = SavedStateHandle()
            val killed = viewModel(stage, savedStateHandle)
            finish(killed)

            val restored = viewModel(stage, savedStateHandle)
            advanceUntilIdle()

            assertEquals(killed.state, restored.state)
        }
    }

    @Test
    fun `한 번 더 보면 새 판으로 기록되고, 앞 판의 점수와 자란 길이를 이어받는다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        finish(viewModel)
        val finished = viewModel.state
        Thread.sleep(5)

        viewModel.sendIntent(ChoiceExamRunIntent.OnClickRestart)
        assertEquals(finished.score, viewModel.state.previousBest)
        assertEquals(finished.growth, viewModel.state.previousGrowth)

        viewModel.answer(isCorrect = true)
        advanceUntilIdle()
        assertEquals(listOf(finished.questions.size, 1), answered.groupBy { it.sessionStartedAtMillis }.map { it.value.size })
    }

    @Test
    fun `결과에서 듣던 문제는 다시 누르거나 끝까지 울리면 멈춘 것으로 보인다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        finish(viewModel)

        viewModel.sendIntent(ChoiceExamRunIntent.OnClickReplay(4))
        assertEquals(4, viewModel.state.replayed)
        viewModel.sendIntent(ChoiceExamRunIntent.OnClickReplay(0))
        assertEquals(0, viewModel.state.replayed)
        viewModel.sendIntent(ChoiceExamRunIntent.OnClickReplay(0))
        assertNull(viewModel.state.replayed)
        assertNull(melodyPlayer.playing)

        viewModel.sendIntent(ChoiceExamRunIntent.OnClickReplay(4))
        advanceUntilIdle()
        assertNull(viewModel.state.replayed)
    }

    @Test
    fun `끝난 뒤에 들어온 뱃지도 보여 주고, 한 번 더 보는 동안에는 보이지 않는다`() = runTest(dispatcher) {
        val (first, second) = Achievement.PRACTICE_STREAK.levels.map { Badge(Achievement.PRACTICE_STREAK, it) }
        val viewModel = viewModel()
        finish(viewModel)

        earnedBadges.update { it + EarnedBadge(first, Clock.System.now().toEpochMilliseconds()) }
        assertEquals(listOf(first), viewModel.state.newBadges)

        viewModel.sendIntent(ChoiceExamRunIntent.OnClickRestart)
        earnedBadges.update { it + EarnedBadge(second, Clock.System.now().toEpochMilliseconds()) }
        assertEquals(emptyList<Badge>(), viewModel.state.newBadges)
    }
}
