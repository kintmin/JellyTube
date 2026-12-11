package com.kintmin.presentation.ui.setting.device_save_select

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.presentation.ui.setting.device_save_select.navigation.SettingDeviceSaveSelectScreenRoute
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingDeviceSaveSelectViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    private fun viewModel(preselectedMediaId: Int?): SettingDeviceSaveSelectViewModel {
        every {
            any<SavedStateHandle>().toRoute(SettingDeviceSaveSelectScreenRoute::class, any())
        } returns SettingDeviceSaveSelectScreenRoute(preselectedMediaId)
        return SettingDeviceSaveSelectViewModel(
            savedStateHandle = SavedStateHandle(),
            fetchAllAudioMediaListFlowUseCase = mockk { every { this@mockk() } returns flowOf(emptyList()) },
            exportAudioMediaListToDeviceUseCase = mockk(relaxed = true),
        )
    }

    @Test
    fun `곡 상세에서 들어오면 그 곡이 골라진 채 시작한다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = viewModel(preselectedMediaId = 7)
        backgroundScope.launch { viewModel.uiState.collect {} }

        assertEquals(1, viewModel.uiState.first { it.checkedItemCount > 0 }.checkedItemCount)
    }

    @Test
    fun `허브에서 들어오면 아무것도 고르지 않은 채 시작한다`() = runTest(UnconfinedTestDispatcher()) {
        val viewModel = viewModel(preselectedMediaId = null)
        backgroundScope.launch { viewModel.uiState.collect {} }

        assertEquals(0, viewModel.uiState.value.checkedItemCount)
    }
}
