package com.kintmin.presentation.ui.ear_training.custom_practice_edit

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.CustomPractice
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.repository.CustomPracticeRepository
import com.kintmin.domain.ear_training.rule.CUSTOM_PRACTICE_KINDS
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.questions
import com.kintmin.domain.ear_training.rule.questionsAsking
import com.kintmin.domain.ear_training.usecase.FetchCustomPracticeListFlowUseCase
import com.kintmin.domain.ear_training.usecase.SaveCustomPracticeUseCase
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.navigation.CustomPracticeEditScreenRoute
import io.mockk.every
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CustomPracticeEditViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeCustomPracticeRepository()

    private fun viewModel(createdAtMillis: Long? = null): CustomPracticeEditViewModel {
        every { any<SavedStateHandle>().toRoute(CustomPracticeEditScreenRoute::class, any()) } returns
            CustomPracticeEditScreenRoute(createdAtMillis)
        return CustomPracticeEditViewModel(
            savedStateHandle = SavedStateHandle(),
            fetchCustomPracticeListFlowUseCase = FetchCustomPracticeListFlowUseCase(repository),
            saveCustomPracticeUseCase = SaveCustomPracticeUseCase(repository),
        )
    }

    private val CustomPracticeEditViewModel.draft get() = checkNotNull(uiState.value.draft)

    /** [names] 만 남도록 켜고 끈다. */
    private fun CustomPracticeEditViewModel.pick(names: Set<String>) {
        val picked = draft.names
        ((picked - names) + (names - picked)).forEach { sendIntent(CustomPracticeEditIntent.OnToggleSound(it)) }
    }

    private fun namesOf(kind: SoundKind) = checkNotNull(kind.questions.choiceNames)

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
    fun `이름이 비었거나 소리를 하나만 골랐으면 저장하지 않는다`() = runTest(dispatcher) {
        val nameless = viewModel()
        nameless.sendIntent(CustomPracticeEditIntent.OnChangeName(" "))
        nameless.sendIntent(CustomPracticeEditIntent.OnClickSave)

        val single = viewModel()
        single.pick(namesOf(SoundKind.INTERVAL).take(1).toSet())
        single.sendIntent(CustomPracticeEditIntent.OnClickSave)

        assertTrue(repository.practices.value.isEmpty())
    }

    @Test
    fun `고른 소리만 묻는 연습이 저장된다`() = runTest(dispatcher) {
        CUSTOM_PRACTICE_KINDS.forEach { kind ->
            val names = namesOf(kind).takeLast(2)
            val viewModel = viewModel()
            viewModel.sendIntent(CustomPracticeEditIntent.OnSelectKind(kind))
            viewModel.pick(names.toSet())
            viewModel.sendIntent(CustomPracticeEditIntent.OnClickSave)

            assertEquals(CustomPracticeEditEvent.NavigateToBack, viewModel.eventFlow.first())
            assertEquals("$kind", names, repository.practices.value.last().questions.choiceNames)
        }
    }

    @Test
    fun `종류를 바꿨다 돌아와도 고른 소리가 남아 있다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        val names = namesOf(SoundKind.INTERVAL).takeLast(2).toSet()
        viewModel.pick(names)

        viewModel.sendIntent(CustomPracticeEditIntent.OnSelectKind(SoundKind.CHORD_KIND))
        viewModel.sendIntent(CustomPracticeEditIntent.OnSelectKind(SoundKind.INTERVAL))

        assertEquals(names, viewModel.draft.names)
    }

    @Test
    fun `만든 연습의 이름만 고치면 나머지는 그대로고 연습이 하나 더 생기지 않는다`() = runTest(dispatcher) {
        CUSTOM_PRACTICE_KINDS.forEach { kind ->
            val questions = checkNotNull(kind.questionsAsking(namesOf(kind).takeLast(2), EarTestLevel.ADVANCED))
            val practice = CustomPractice(createdAtMillis = 7, name = "연습", questions = questions, listenLimit = 2, questionCount = 50)
            repository.practices.value = listOf(practice)

            val viewModel = viewModel(practice.createdAtMillis)
            viewModel.sendIntent(CustomPracticeEditIntent.OnChangeName("고친 이름"))
            viewModel.sendIntent(CustomPracticeEditIntent.OnClickSave)

            assertEquals(listOf(practice.copy(name = "고친 이름")), repository.practices.value)
        }
    }

    @Test
    fun `저장하지 못하면 알리고, 고르던 것은 그대로 남는다`() = runTest(dispatcher) {
        repository.canSave = false
        val viewModel = viewModel()
        viewModel.sendIntent(CustomPracticeEditIntent.OnChangeName("새 연습"))
        val draft = viewModel.draft

        viewModel.sendIntent(CustomPracticeEditIntent.OnClickSave)

        assertTrue(viewModel.eventFlow.first() is CustomPracticeEditEvent.ShowToast)
        assertEquals(draft, viewModel.draft)
    }

    private class FakeCustomPracticeRepository : CustomPracticeRepository {
        val practices = MutableStateFlow(emptyList<CustomPractice>())
        var canSave = true

        override suspend fun save(practice: CustomPractice): Result<Unit> {
            if (!canSave) return Result.failure(IllegalStateException())
            practices.update { all -> all.filter { it.createdAtMillis != practice.createdAtMillis } + practice }
            return Result.success(Unit)
        }

        override suspend fun delete(createdAtMillis: Long): Result<Unit> = Result.success(Unit)

        override fun getCustomPracticeListFlow(): Flow<List<CustomPractice>> = practices
    }
}
