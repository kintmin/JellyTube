package com.kintmin.presentation.ui.ear_training.custom_practice_run

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.Achievement
import com.kintmin.domain.ear_training.model.Badge
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTrainingMode
import com.kintmin.domain.ear_training.model.EarnedBadge
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.repository.CustomPracticeRepository
import com.kintmin.domain.ear_training.repository.EarnedBadgeRepository
import com.kintmin.domain.ear_training.rule.CUSTOM_PRACTICE_KINDS
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.domain.ear_training.usecase.FetchCustomPracticeListFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchNewBadgesFlowUseCase
import com.kintmin.domain.ear_training.usecase.FetchSeaCreatureGrowthFlowUseCase
import com.kintmin.domain.ear_training.usecase.RecordAnsweredQuestionUseCase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.FakeAnsweredQuestionRepository
import com.kintmin.presentation.ui.ear_training.common.VirtualMelodyPlayer
import com.kintmin.presentation.ui.ear_training.common.question.pickOneAnswer
import com.kintmin.presentation.ui.ear_training.custom_practice_run.navigation.CustomPracticeRunScreenRoute
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class CustomPracticeRunViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val melodyPlayer = VirtualMelodyPlayer(dispatcher.scheduler)
    private val questionRepository = FakeAnsweredQuestionRepository(savingMillis = 100)
    private val earnedBadges = MutableStateFlow(emptyList<EarnedBadge>())
    private val earnedBadgeRepository = mockk<EarnedBadgeRepository> { every { getEarnedBadgeListFlow() } returns earnedBadges }

    private val answered get() = questionRepository.questions.value

    private fun practice(kind: SoundKind = SoundKind.INTERVAL, listenLimit: Int? = null) =
        CustomPractice(createdAtMillis = 7, name = "연습", questions = kind.questions, listenLimit = listenLimit, questionCount = 10)

    private fun viewModel(
        practice: CustomPractice = practice(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ): CustomPracticeRunViewModel {
        every { any<SavedStateHandle>().toRoute(CustomPracticeRunScreenRoute::class, any()) } returns
            CustomPracticeRunScreenRoute(practice.createdAtMillis)
        val practiceRepository = mockk<CustomPracticeRepository> { every { getCustomPracticeListFlow() } returns flowOf(listOf(practice)) }
        return CustomPracticeRunViewModel(
            savedStateHandle = savedStateHandle,
            melodyPlayer = melodyPlayer,
            playbackController = mockk(relaxed = true),
            fetchCustomPracticeListFlowUseCase = FetchCustomPracticeListFlowUseCase(practiceRepository),
            fetchSeaCreatureGrowthFlowUseCase = FetchSeaCreatureGrowthFlowUseCase(questionRepository),
            fetchNewBadgesFlowUseCase = FetchNewBadgesFlowUseCase(earnedBadgeRepository),
            recordAnsweredQuestionUseCase = RecordAnsweredQuestionUseCase(questionRepository, mockk(relaxed = true)),
        )
    }

    private val CustomPracticeRunViewModel.state get() = checkNotNull(uiState.value)
    private val CustomPracticeRunViewModel.phase get() = state.asked.state.phase

    /** 잇달아 누르면 두 번 누른 것으로 걸러진다. 푸는 동안에는 아무 일도 하지 않는 다른 버튼을 사이에 눌러 기다리지 않게 한다. */
    private fun CustomPracticeRunViewModel.proceed() {
        sendIntent(CustomPracticeRunIntent.OnClickRestart)
        sendIntent(CustomPracticeRunIntent.OnClickProceed)
    }

    private fun CustomPracticeRunViewModel.listen() = sendIntent(CustomPracticeRunIntent.OnClickListen(EarTestPart.WHOLE))

    private fun CustomPracticeRunViewModel.choose(isCorrect: Boolean) =
        sendIntent(CustomPracticeRunIntent.OnAnswer(state.asked.pickOneAnswer(isCorrect)))

    /** 들려주는 것부터 확인까지. */
    private fun CustomPracticeRunViewModel.answer(isCorrect: Boolean) {
        proceed()
        choose(isCorrect)
        proceed()
    }

    private fun TestScope.finish(viewModel: CustomPracticeRunViewModel) {
        while (!viewModel.state.isOver) viewModel.answer(isCorrect = true)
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
    fun `만들 수 있는 어느 종류든 답한 것이 과 없이 그 소리의 종류로 남는다`() = runTest(dispatcher) {
        CUSTOM_PRACTICE_KINDS.forEach { kind ->
            val viewModel = viewModel(practice(kind))
            listOf(true, false).forEach { isCorrect ->
                viewModel.answer(isCorrect)
                advanceUntilIdle()

                val record = answered.last()
                assertEquals("$kind", isCorrect, record.answer == record.chosen)
                assertEquals(kind, record.soundKind)
                assertNull(record.lesson)
                assertEquals(EarTrainingMode.CUSTOM_PRACTICE, record.mode)
            }
        }
    }

    @Test
    fun `정한 횟수를 다 들으면 답할 때까지 들려주지 않고, 답한 뒤에는 다시 들려준다`() = runTest(dispatcher) {
        val viewModel = viewModel(practice(listenLimit = 2))
        viewModel.proceed()
        advanceUntilIdle()
        viewModel.listen()
        assertNotNull(melodyPlayer.playing)
        advanceUntilIdle()

        viewModel.listen()
        assertNull(melodyPlayer.playing)

        viewModel.choose(isCorrect = true)
        viewModel.proceed()
        viewModel.listen()
        assertNotNull(melodyPlayer.playing)
    }

    @Test
    fun `가려져서 끊긴 것은 들은 횟수에 들지 않고, 스스로 멈춘 것은 든다`() = runTest(dispatcher) {
        val viewModel = viewModel(practice(listenLimit = 1))
        viewModel.proceed()
        viewModel.sendIntent(CustomPracticeRunIntent.OnStop)
        assertNull(melodyPlayer.playing)

        viewModel.listen()
        assertNotNull(melodyPlayer.playing)

        viewModel.listen()
        assertNull(melodyPlayer.playing)
        viewModel.listen()
        assertNull(melodyPlayer.playing)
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
    fun `앱이 종료됐다 열려도 답한 데부터 잇고, 앞서 맞힌 것을 두 번 세지 않는다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        val killed = viewModel(savedStateHandle = savedStateHandle)
        listOf(true, false, true).forEach { killed.answer(it) }
        advanceUntilIdle()

        val restored = viewModel(savedStateHandle = savedStateHandle)
        assertEquals(killed.state.answers, restored.state.answers)
        assertEquals(killed.state.growth, restored.state.growth)
        assertNotEquals(SeaCreatureGrowth(), restored.state.growth)

        restored.answer(isCorrect = true)
        advanceUntilIdle()
        assertEquals(1, answered.map { it.sessionStartedAtMillis }.distinct().size)
    }

    @Test
    fun `결과를 보다가 앱이 종료됐다 열려도 결과를 보여 준다`() = runTest(dispatcher) {
        val savedStateHandle = SavedStateHandle()
        finish(viewModel(savedStateHandle = savedStateHandle))

        assertTrue(viewModel(savedStateHandle = savedStateHandle).state.isFinished)
    }

    @Test
    fun `한 번 더 하면 새 판으로 기록되고, 바다 생물은 앞 판에서 자란 채로 시작한다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        finish(viewModel)
        val finished = viewModel.state
        // 판을 시작한 때로 판을 가른다. 시계의 눈금이 바뀔 틈을 둔다.
        Thread.sleep(5)

        viewModel.sendIntent(CustomPracticeRunIntent.OnClickRestart)
        assertFalse(viewModel.state.isFinished)
        assertEquals(Phase.READY, viewModel.phase)
        assertEquals(finished.growth, viewModel.state.previousGrowth)

        viewModel.answer(isCorrect = true)
        advanceUntilIdle()
        assertEquals(listOf(finished.answers.size, 1), answered.groupBy { it.sessionStartedAtMillis }.map { it.value.size })
    }

    @Test
    fun `끝난 뒤에 들어온 뱃지도 보여 주고, 한 번 더 하는 동안에는 보이지 않는다`() = runTest(dispatcher) {
        val (first, second) = Achievement.PRACTICE_STREAK.levels.map { Badge(Achievement.PRACTICE_STREAK, it) }
        val viewModel = viewModel()
        finish(viewModel)

        earnedBadges.update { it + EarnedBadge(first, Clock.System.now().toEpochMilliseconds()) }
        assertEquals(listOf(first), viewModel.state.newBadges)

        viewModel.sendIntent(CustomPracticeRunIntent.OnClickRestart)
        earnedBadges.update { it + EarnedBadge(second, Clock.System.now().toEpochMilliseconds()) }
        assertEquals(emptyList<Badge>(), viewModel.state.newBadges)
    }
}
