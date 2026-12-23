package com.kintmin.presentation.ui.lyrics_viewer

import androidx.lifecycle.SavedStateHandle
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.lyrics.model.LyricsLine
import com.kintmin.domain.lyrics.model.LyricsVariant
import com.kintmin.domain.lyrics.usecase.GetAvailableLyricsVariantsUseCase
import com.kintmin.domain.lyrics.usecase.GetLyricsVariantUseCase
import com.kintmin.domain.lyrics.usecase.GetPlaybackLyricsUseCase
import com.kintmin.domain.lyrics.usecase.IsLyricsTranslationSupportedUseCase
import com.kintmin.presentation.app_scope.NotificationNotice
import com.kintmin.presentation.port.playback.PlaybackController
import com.kintmin.presentation.port.background_work.StartLyricsVariantCreation
import com.kintmin.presentation.port.playback.MediaControlData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import androidx.navigation.toRoute
import com.kintmin.presentation.ui.lyrics_viewer.navigation.LyricsViewerScreenRoute
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsViewerViewModelTest {

    private val audioMediaId = 7

    private fun mediaControlData(mediaId: String) = MediaControlData(
        mediaId = mediaId,
        mediaFileUri = "/audios/$mediaId.m4a",
        mediaTitle = "제목$mediaId",
        mediaDescription = "",
        mediaArtist = "",
        mediaDurationMs = 51_000L,
        mediaArtworkFileUri = null,
    )

    private var playing: MediaControlData? = mediaControlData(audioMediaId.toString())
    private var isPlaying = true
    private var position = 1_500L

    private var parsedLines: List<LyricsLine> = listOf(
        LyricsLine(timeMs = 1_000L, text = "첫 줄"),
        LyricsLine(timeMs = 5_000L, text = "둘째 줄"),
    )

    private val controller = mockk<PlaybackController>(relaxed = true) {
        every { this@mockk.isPlaying } answers { this@LyricsViewerViewModelTest.isPlaying }
        every { playingMediaItem } answers { playing }
        every { currentPosition } answers { position }
        every { playbackSpeed } returns 1f
    }

    private val aggregate = mockk<PlaylistTrackAggregate>(relaxed = true) {
        every { audioMedia.lyricFileFullPath } returns "/lyrics/7.lrc"
        every { audioMedia.name } returns "제목7"
    }

    private val variantCreation = CompletableDeferred<Unit>()
    private var transliterationFile: Result<List<LyricsLine>> = Result.failure(IllegalStateException())

    private val startVariantCreation = mockk<StartLyricsVariantCreation> {
        coEvery { this@mockk.invoke(any(), any(), any()) } coAnswers { variantCreation.await() }
    }
    private var translationSupported = true
    private val notificationNotice = mockk<NotificationNotice>(relaxed = true)

    private fun viewModel() = LyricsViewerViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchAudioMediaDetailFlowUseCase = mockk<FetchAudioMediaDetailFlowUseCase> {
            every { this@mockk.invoke(any()) } returns flowOf(listOf(aggregate))
        },
        getPlaybackLyricsUseCase = mockk<GetPlaybackLyricsUseCase> {
            coEvery { this@mockk.invoke(any()) } answers { parsedLines }
        },
        deleteAudioMediaLyricsUseCase = mockk(relaxed = true),
        getAvailableLyricsVariantsUseCase = mockk<GetAvailableLyricsVariantsUseCase> {
            coEvery { this@mockk.invoke(any()) } returns emptySet()
        },
        getLyricsVariantUseCase = mockk<GetLyricsVariantUseCase> {
            coEvery { this@mockk.invoke(any(), LyricsVariant.TRANSLATION) } returns Result.failure(IllegalStateException())
            coEvery { this@mockk.invoke(any(), LyricsVariant.TRANSLITERATION) } answers { transliterationFile }
        },
        isLyricsTranslationSupportedUseCase = mockk<IsLyricsTranslationSupportedUseCase> {
            every { this@mockk.invoke() } answers { translationSupported }
        },
        executeLyricsVariantCreation = startVariantCreation,
        playbackController = controller,
        notificationNotice = notificationNotice,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(LyricsViewerScreenRoute::class, any())
        } returns LyricsViewerScreenRoute(audioMediaId)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @Test
    fun `이 곡이 재생 중이면 줄을 눌러 그 줄의 시간으로 이동한다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(LyricsViewerIntent.OnRefreshPosition)
        assertTrue(viewModel.uiState.value.canSeek)

        viewModel.sendIntent(LyricsViewerIntent.OnClickLine(1))

        verify(exactly = 1) { controller.seek(5_000L.milliseconds) }
    }

    @Test
    fun `다른 곡이 재생 중이면 줄을 눌러도 이동하지 않는다`() {
        playing = mediaControlData("99")
        val viewModel = viewModel()
        viewModel.sendIntent(LyricsViewerIntent.OnRefreshPosition)

        viewModel.sendIntent(LyricsViewerIntent.OnClickLine(1))

        assertFalse(viewModel.uiState.value.canSeek)
        verify(exactly = 0) { controller.seek(any()) }
    }

    @Test
    fun `싱크가 없는 가사는 재생 중이어도 누를 수 없다`() {
        parsedLines = listOf(LyricsLine(timeMs = null, text = "첫 줄"))
        val viewModel = viewModel()
        viewModel.sendIntent(LyricsViewerIntent.OnRefreshPosition)

        viewModel.sendIntent(LyricsViewerIntent.OnClickLine(0))

        assertFalse(viewModel.uiState.value.canSeek)
        verify(exactly = 0) { controller.seek(any()) }
    }

    @Test
    fun `다음 줄이 폴링 사이에 오면 그 시각에 활성 줄이 넘어간다`() = runTest {
        position = 4_900L
        val viewModel = viewModel()
        viewModel.sendIntent(LyricsViewerIntent.OnRefreshPosition)
        assertEquals(0, viewModel.uiState.value.activeIndex)

        advanceTimeBy(100)
        runCurrent()

        assertEquals(1, viewModel.uiState.value.activeIndex)
    }

    @Test
    fun `멈춘 동안에는 다음 줄로 넘어가지 않는다`() = runTest {
        position = 4_900L
        val viewModel = viewModel()
        viewModel.sendIntent(LyricsViewerIntent.OnRefreshPosition)

        isPlaying = false
        advanceTimeBy(100)
        runCurrent()

        assertEquals(0, viewModel.uiState.value.activeIndex)
    }

    @Test
    fun `번역을 요청한 뒤 다시 눌러도 작업을 한 번만 건다`() {
        val viewModel = viewModel()

        viewModel.sendIntent(LyricsViewerIntent.OnClickCreateTranslation)
        viewModel.sendIntent(LyricsViewerIntent.OnClickCreateTranslation)

        assertTrue(viewModel.uiState.value.isCreatingTranslation)
        coVerify(exactly = 1) {
            startVariantCreation(
                audioMediaId = audioMediaId,
                lyricFileFullPath = any(),
                variant = LyricsVariant.TRANSLATION,
            )
        }
    }

    @Test
    fun `번역을 지원하지 않는 기기에서는 만들지 않고 알린다`() = runTest {
        translationSupported = false
        val viewModel = viewModel()

        viewModel.sendIntent(LyricsViewerIntent.OnClickCreateTranslation)

        assertTrue(viewModel.eventFlow.first() is LyricsViewerEvent.ShowToast)
        assertFalse(viewModel.uiState.value.isCreatingTranslation)
        coVerify(exactly = 0) { startVariantCreation(any(), any(), any()) }
    }

    @Test
    fun `번역을 시작하면 끝났을 때 알릴지 묻는다`() {
        val viewModel = viewModel()

        viewModel.sendIntent(LyricsViewerIntent.OnClickCreateTranslation)

        verify { notificationNotice.onResultWorkStarted() }
    }

    @Test
    fun `번역을 지원하지 않는 기기에서는 알릴지 묻지 않는다`() {
        translationSupported = false
        val viewModel = viewModel()

        viewModel.sendIntent(LyricsViewerIntent.OnClickCreateTranslation)

        verify(exactly = 0) { notificationNotice.onResultWorkStarted() }
    }

    @Test
    fun `음차 작업이 끝나면 만드는 중을 풀고 만든 음차를 보인다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(LyricsViewerIntent.OnClickCreateTransliteration)
        assertTrue(viewModel.uiState.value.isCreatingTransliteration)

        transliterationFile = Result.success(
            listOf(LyricsLine(timeMs = 1_000L, text = "첫 음차"), LyricsLine(timeMs = 5_000L, text = "둘째 음차")),
        )
        variantCreation.complete(Unit)

        assertFalse(viewModel.uiState.value.isCreatingTransliteration)
        assertEquals(listOf("첫 음차", "둘째 음차"), viewModel.uiState.value.transliterationLines)
    }

    @Test
    fun `음차 작업이 실패해도 만드는 중을 풀어 다시 누를 수 있다`() {
        val viewModel = viewModel()
        viewModel.sendIntent(LyricsViewerIntent.OnClickCreateTransliteration)

        variantCreation.complete(Unit)

        assertFalse(viewModel.uiState.value.isCreatingTransliteration)
        assertEquals(null, viewModel.uiState.value.transliterationLines)
    }
}
