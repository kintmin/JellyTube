package com.kintmin.presentation.ui.main.youtube_search

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlace
import com.kintmin.domain.audio_media.usecase.FindOwnedAudioMediaPlaceUseCase
import com.kintmin.presentation.port.StartYoutubeDownload
import com.kintmin.presentation.ui.main.MainTabItem
import com.kintmin.presentation.ui.main.navigation.MainScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class YoutubeDownloadViewModelTest {

    private val url = "https://www.youtube.com/watch?v=a"
    private var place: OwnedAudioMediaPlace? = null
    private val startDownload = mockk<StartYoutubeDownload>(relaxed = true)
    private val findPlace = mockk<FindOwnedAudioMediaPlaceUseCase> {
        coEvery { this@mockk(url, 3) } answers { Result.success(place) }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every { any<SavedStateHandle>().toRoute(MainScreenRoute::class, any()) } returns MainScreenRoute(MainTabItem.Search)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    private fun viewModel() = YoutubeDownloadViewModel(SavedStateHandle(), startDownload, findPlace)

    private suspend fun toastOnClick(place: OwnedAudioMediaPlace?): String {
        this.place = place
        val viewModel = viewModel()
        viewModel.sendIntent(YoutubeDownloadIntent.OnClickDownload(url, 3))
        return (viewModel.eventFlow.first() as YoutubeDownloadEvent.ShowToast).message
    }

    @Test
    fun `받은 적 없는 곡만 받기로 넘긴다`() {
        viewModel().sendIntent(YoutubeDownloadIntent.OnClickDownload(url, 3))

        verify(exactly = 1) { startDownload(url, 3) }
    }

    @Test
    fun `이미 있는 곡은 받기로 넘기지 않고 담긴 자리를 이 화면에서 알린다`() = runTest {
        assertEquals("이미 '드라이브' 에 있는 곡입니다.", toastOnClick(OwnedAudioMediaPlace.Playlists(listOf("드라이브"))))
        assertEquals("이미 '미분류' 에 있는 곡입니다.", toastOnClick(OwnedAudioMediaPlace.Playlists(listOf("미분류"))))
        assertEquals(
            "이미 '드라이브' 등 3곳에 있는 곡입니다.",
            toastOnClick(OwnedAudioMediaPlace.Playlists(listOf("드라이브", "운동", "즐겨찾기"))),
        )
        assertEquals("이미 비밀 플레이리스트에 있는 곡입니다.", toastOnClick(OwnedAudioMediaPlace.Secret))
        verify(exactly = 0) { startDownload(any(), any()) }
    }

    @Test
    fun `이미 받은 곡인지 확인하지 못하면 받기로 넘기지 않고 다시 누르게 한다`() = runTest {
        coEvery { findPlace(url, 3) } returns Result.failure(IllegalStateException("db"))

        val viewModel = viewModel()
        viewModel.sendIntent(YoutubeDownloadIntent.OnClickDownload(url, 3))

        assertEquals(YoutubeDownloadEvent.ShowToast("이미 받은 곡인지 확인하지 못했습니다. 다시 눌러 주세요."), viewModel.eventFlow.first())
        verify(exactly = 0) { startDownload(any(), any()) }
    }

    @Test
    fun `이미 있는 곡을 다시 누르면 같은 자리를 다시 알린다`() = runTest {
        place = OwnedAudioMediaPlace.Secret
        val viewModel = viewModel()

        viewModel.sendIntent(YoutubeDownloadIntent.OnClickDownload(url, 3))
        viewModel.eventFlow.first()
        viewModel.sendIntent(YoutubeDownloadIntent.OnClickDownload(url, 3))

        assertEquals(YoutubeDownloadEvent.ShowToast("이미 비밀 플레이리스트에 있는 곡입니다."), viewModel.eventFlow.first())
    }

    @Test
    fun `유튜브 홈 이동을 연달아 누르면 한 번만 홈을 다시 읽는다`() = runTest {
        val viewModel = viewModel()

        viewModel.sendIntent(YoutubeDownloadIntent.OnClickYoutubeHome)
        viewModel.sendIntent(YoutubeDownloadIntent.OnClickYoutubeHome)
        viewModel.sendIntent(YoutubeDownloadIntent.OnShowToast("다음"))

        assertEquals(YoutubeDownloadEvent.LoadYoutubeHome, viewModel.eventFlow.first())
        assertEquals(YoutubeDownloadEvent.ShowToast("다음"), viewModel.eventFlow.first())
    }
}
