package com.kintmin.presentation.ui.music_making

import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectFlowUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MelodyProjectsViewModelTest {

    private val firstTime = LocalDateTime(2026, 1, 1, 0, 0)
    private val laterTime = LocalDateTime(2026, 1, 2, 0, 0)
    private val stored = MutableStateFlow(emptyList<MelodyProject>())
    private val unreadableIds = mutableSetOf<Int>()

    private val fetchProject = mockk<FetchMelodyProjectFlowUseCase> {
        every { this@mockk(any()) } answers {
            flowOf(stored.value.find { it.id == firstArg() && it.id !in unreadableIds })
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = MelodyProjectsViewModel(
        fetchMelodyProjectsFlowUseCase = mockk {
            every { this@mockk() } returns stored.map { list ->
                list.map { MelodyProjectSummary(it.id, it.name, it.changedTime, it.audioMediaId, it.isUnfinished) }
            }
        },
        fetchSavingMelodyProjectIdsFlowUseCase = mockk { every { this@mockk() } returns flowOf(emptySet()) },
        fetchMelodyProjectFlowUseCase = fetchProject,
        createMelodyProjectUseCase = mockk(),
        renameMelodyProjectUseCase = mockk(),
        deleteMelodyProjectUseCase = mockk(),
    )

    private fun project(id: Int, bpm: Int = 120, changedTime: LocalDateTime = firstTime) = MelodyProject(
        id = id, name = "멜로디 $id", score = MelodyScore(bpm = bpm, layers = emptyList()),
        createdTime = firstTime, changedTime = changedTime, audioMediaId = null, isUnfinished = true,
    )

    private val MelodyProjectsViewModel.bpmById: Map<Int, Int?>
        get() = uiState.value.projectList.orEmpty().associate { it.id to it.score?.bpm }

    @Test
    fun `화면이 구독하기 전에 목록을 읽기 시작한다`() = runTest(UnconfinedTestDispatcher()) {
        stored.value = listOf(project(1))

        assertEquals(setOf(1), viewModel().bpmById.keys)
    }

    @Test
    fun `목록은 모두 보이고 악보는 화면에 나온 것만 읽는다`() = runTest(UnconfinedTestDispatcher()) {
        stored.value = listOf(project(1), project(2), project(3))
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.sendIntent(MelodyProjectsIntent.OnShowProject(2, firstTime))

        assertEquals(mapOf(1 to null, 2 to 120, 3 to null), viewModel.bpmById)
    }

    @Test
    fun `고친 프로젝트는 다시 읽고 그동안 앞서 읽은 악보를 보인다`() = runTest(UnconfinedTestDispatcher()) {
        stored.value = listOf(project(1, bpm = 100))
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.sendIntent(MelodyProjectsIntent.OnShowProject(1, firstTime))

        stored.value = listOf(project(1, bpm = 140, changedTime = laterTime))
        assertEquals(mapOf(1 to 100), viewModel.bpmById)

        viewModel.sendIntent(MelodyProjectsIntent.OnShowProject(1, laterTime))
        assertEquals(mapOf(1 to 140), viewModel.bpmById)
    }

    @Test
    fun `읽을 수 없는 프로젝트도 목록에 남고 누르면 열지 않고 알린다`() = runTest(UnconfinedTestDispatcher()) {
        stored.value = listOf(project(1), project(2))
        unreadableIds += 1
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.uiState.collect {} }
        val events = mutableListOf<MelodyProjectsEvent>()
        backgroundScope.launch { viewModel.eventFlow.collect { events += it } }
        viewModel.sendIntent(MelodyProjectsIntent.OnShowProject(1, firstTime))

        viewModel.sendIntent(MelodyProjectsIntent.OnClickProject(1))

        assertEquals(setOf(1, 2), viewModel.bpmById.keys)
        assertEquals(listOf<MelodyProjectsEvent>(MelodyProjectsEvent.ShowUnreadableDialog), events)
    }
}
