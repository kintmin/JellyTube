package com.kintmin.presentation.ui.data_migration_share_melody_project

import com.kintmin.domain.melody_studio.model.MelodyProject
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.model.MelodyScore
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DataMigrationShareMelodyProjectViewModelTest {

    private val time = LocalDateTime(2026, 1, 1, 0, 0)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun project(id: Int) = MelodyProject(id, "", MelodyScore(bpm = 90), time, time, null, isUnfinished = true)

    private fun viewModel(vararg ids: Int, read: suspend (Int) -> MelodyProject?) = DataMigrationShareMelodyProjectViewModel(
        fetchMelodyProjectsFlowUseCase = mockk {
            every { this@mockk() } returns flowOf(ids.map { MelodyProjectSummary(it, "멜로디 $it", time, null, isUnfinished = true) })
        },
        fetchMelodyProjectFlowUseCase = mockk {
            every { this@mockk(any()) } answers {
                val id = firstArg<Int>()
                flow { emit(read(id)) }
            }
        },
    )

    @Test
    fun `읽을 수 없는 프로젝트는 모두 골라도 빠지고, 다 가려내기 전에는 보낼 수 없다`() = runTest(UnconfinedTestDispatcher()) {
        val canRead = CompletableDeferred<Unit>()
        val viewModel = viewModel(1, 2) { id ->
            canRead.await()
            project(id).takeIf { id != 2 }
        }
        backgroundScope.launch { viewModel.uiState.collect {} }

        viewModel.sendIntent(DataMigrationShareMelodyProjectIntent.OnClickSelectAll)
        assertFalse(viewModel.uiState.value.isSendEnabled)

        canRead.complete(Unit)
        assertEquals(listOf(1), viewModel.uiState.value.checkedProjectIdList)
        assertTrue(viewModel.uiState.value.isSendEnabled)
        assertTrue(viewModel.uiState.value.isAllChecked)
    }

    @Test
    fun `악보를 읽기 전에 목록을 모두 보이고, 악보는 화면에 나온 것만 읽는다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = viewModel(1, 2) { project(it) }
        backgroundScope.launch { viewModel.uiState.collect {} }
        fun bpmById() = viewModel.uiState.value.projectList.associate { it.id to it.score?.bpm }

        assertEquals(mapOf(1 to null, 2 to null), bpmById())

        viewModel.sendIntent(DataMigrationShareMelodyProjectIntent.OnShowProject(2))
        assertEquals(mapOf(1 to null, 2 to 90), bpmById())
    }
}
