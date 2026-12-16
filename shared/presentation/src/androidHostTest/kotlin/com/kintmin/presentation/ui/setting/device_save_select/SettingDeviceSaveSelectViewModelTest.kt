package com.kintmin.presentation.ui.setting.device_save_select

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.usecase.FetchAllAudioMediaListFlowUseCase
import com.kintmin.presentation.ui.setting.device_save_select.navigation.SettingDeviceSaveSelectScreenRoute
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingDeviceSaveSelectViewModelTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(SettingDeviceSaveSelectScreenRoute::class, any())
        } returns SettingDeviceSaveSelectScreenRoute()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @Test
    fun `곡 목록이 오기 전에는 빈 목록이 아니라 불러오는 중이다`() = runTest(UnconfinedTestDispatcher()) {
        val audioMediaListFlow = MutableSharedFlow<List<AudioMedia>>()
        val viewModel = SettingDeviceSaveSelectViewModel(
            savedStateHandle = SavedStateHandle(),
            fetchAllAudioMediaListFlowUseCase = mockk<FetchAllAudioMediaListFlowUseCase> {
                every { this@mockk.invoke() } returns audioMediaListFlow
            },
            exportAudioMediaListToDeviceUseCase = mockk(relaxed = true),
        )
        backgroundScope.launch { viewModel.uiState.collect {} }

        assertNull(viewModel.uiState.value.audioMediaList)

        audioMediaListFlow.emit(emptyList())

        assertEquals(emptyList<Any>(), viewModel.uiState.value.audioMediaList)
    }
}
