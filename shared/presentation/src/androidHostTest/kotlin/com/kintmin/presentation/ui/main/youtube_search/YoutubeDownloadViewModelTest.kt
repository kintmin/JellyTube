package com.kintmin.presentation.ui.main.youtube_search

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlacement
import com.kintmin.domain.audio_media.usecase.IsAudioMediaDownloadingUseCase
import com.kintmin.domain.audio_media.usecase.PlaceOwnedAudioMediaOnDownloadUseCase
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.port.background_work.StartYoutubeDownload
import com.kintmin.presentation.ui.main.MainTabItem
import com.kintmin.presentation.ui.main.navigation.MainScreenRoute
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class YoutubeDownloadViewModelTest {

    private val url = "https://www.youtube.com/watch?v=a"
    private var placement: OwnedAudioMediaPlacement? = null
    private val needsRelease = OwnedAudioMediaPlacement.NeedsSecretRelease("밤편지", listOf("비밀"), "드라이브")
    private val startDownload = mockk<StartYoutubeDownload>(relaxed = true)
    private val place = mockk<PlaceOwnedAudioMediaOnDownloadUseCase> {
        coEvery { this@mockk(url, 3, false) } answers { Result.success(placement) }
        coEvery { this@mockk(url, 3, true) } returns
            Result.success(OwnedAudioMediaPlacement.Added("드라이브", isReleasedFromSecret = true, isUnlinkedFromOpenPlaylists = false))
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

    private var downloading = false
    private val isDownloading = mockk<IsAudioMediaDownloadingUseCase> { every { this@mockk(url) } answers { downloading } }
    private val notificationNotice = mockk<NotificationNotice>(relaxed = true)

    private fun viewModel() = YoutubeDownloadViewModel(SavedStateHandle(), startDownload, place, isDownloading, notificationNotice)

    private fun YoutubeDownloadViewModel.click() = sendIntent(YoutubeDownloadIntent.OnClickDownload(url, 3))

    @Test
    fun `받은 적 없는 곡만 받기로 넘긴다`() {
        viewModel().click()

        verify(exactly = 1) { startDownload(url, 3) }
    }

    @Test
    fun `받는 중인 곡을 다시 누르면 받기로 넘기지 않고 받는 중이라 알린다`() = runTest {
        downloading = true
        val viewModel = viewModel()

        viewModel.click()

        assertTrue(viewModel.eventFlow.first() is YoutubeDownloadEvent.ShowToast)
        verify(exactly = 0) { startDownload(any(), any()) }
    }

    @Test
    fun `받기가 끝난 곡은 같은 화면에서 다시 눌러도 받는 중이라 하지 않고 받을 곳에 담는다`() = runTest {
        val viewModel = viewModel()
        viewModel.click()
        placement = OwnedAudioMediaPlacement.Added("운동", isReleasedFromSecret = false, isUnlinkedFromOpenPlaylists = false)

        viewModel.click()

        assertTrue((viewModel.eventFlow.first() as YoutubeDownloadEvent.ShowToast).message.contains("운동"))
        verify(exactly = 1) { startDownload(url, 3) }
    }

    @Test
    fun `받기로 넘긴 경우에만 끝났을 때 알릴지 묻는다`() = runTest {
        placement = OwnedAudioMediaPlacement.SecretLocked
        viewModel().click()
        verify(exactly = 0) { notificationNotice.onResultWorkStarted() }

        placement = null
        viewModel().click()
        verify(exactly = 1) { notificationNotice.onResultWorkStarted() }
    }

    @Test
    fun `이미 있는 곡은 받기로 넘기지 않고 이 화면에서 결과를 알린다`() = runTest {
        placement = OwnedAudioMediaPlacement.AlreadyInTarget("드라이브")
        val viewModel = viewModel()

        viewModel.click()

        assertTrue(viewModel.eventFlow.first() is YoutubeDownloadEvent.ShowToast)
        verify(exactly = 0) { startDownload(any(), any()) }
    }

    @Test
    fun `이미 받은 곡인지 확인하지 못하면 받기로 넘기지 않고 다시 누르게 한다`() = runTest {
        coEvery { place(url, 3, false) } returns Result.failure(IllegalStateException("db"))
        val viewModel = viewModel()

        viewModel.click()

        assertTrue(viewModel.eventFlow.first() is YoutubeDownloadEvent.ShowToast)
        verify(exactly = 0) { startDownload(any(), any()) }
    }

    @Test
    fun `이미 있는 곡을 다시 누르면 받는 중이라 하지 않고 같은 결과를 다시 알린다`() = runTest {
        placement = OwnedAudioMediaPlacement.SecretLocked
        val viewModel = viewModel()

        viewModel.click()
        val first = viewModel.eventFlow.first()
        viewModel.click()

        assertEquals(first, viewModel.eventFlow.first())
    }

    @Test
    fun `비밀에서 빼야 하면 묻고 고르기 전에는 빼지 않는다`() = runTest {
        placement = needsRelease
        val viewModel = viewModel()

        viewModel.click()

        assertNotNull(viewModel.uiState.value.pendingSecretChange)
        coVerify(exactly = 0) { place(any(), any(), true) }
    }

    @Test
    fun `일반 곡을 비밀 플레이리스트로 옮겨야 하면 담기 전에 묻는다`() = runTest {
        placement = OwnedAudioMediaPlacement.NeedsSecretMove("밤편지", "비밀")
        val viewModel = viewModel()

        viewModel.click()

        assertTrue(viewModel.uiState.value.pendingSecretChange is PendingSecretChange.Move)
        coVerify(exactly = 0) { place(any(), any(), true) }
    }

    @Test
    fun `빼고 담기를 고르면 비밀에서 빼 담고 결과를 알린다`() = runTest {
        placement = needsRelease
        val viewModel = viewModel()

        viewModel.click()
        viewModel.sendIntent(YoutubeDownloadIntent.OnConfirmSecretChange)

        assertNull(viewModel.uiState.value.pendingSecretChange)
        coVerify(exactly = 1) { place(url, 3, true) }
        assertTrue(viewModel.eventFlow.first() is YoutubeDownloadEvent.ShowToast)
    }

    @Test
    fun `취소하면 비밀에서 빼지 않는다`() = runTest {
        placement = needsRelease
        val viewModel = viewModel()

        viewModel.click()
        viewModel.sendIntent(YoutubeDownloadIntent.OnDismissSecretChange)
        viewModel.sendIntent(YoutubeDownloadIntent.OnConfirmSecretChange)

        assertNull(viewModel.uiState.value.pendingSecretChange)
        coVerify(exactly = 0) { place(any(), any(), true) }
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
