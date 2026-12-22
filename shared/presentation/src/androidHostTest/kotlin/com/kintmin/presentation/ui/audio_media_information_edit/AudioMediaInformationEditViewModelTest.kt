package com.kintmin.presentation.ui.audio_media_information_edit

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.usecase.DeleteAudioMediaUseCase
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.melody_studio.usecase.FetchMelodyProjectIdByAudioMediaIdFlowUseCase
import com.kintmin.domain.playlist.usecase.FetchAllPlaylistFlowUseCase
import com.kintmin.domain.thumbnail_edit.usecase.ObserveHasThumbnailEditUseCase
import com.kintmin.presentation.ui.audio_media_detail.navigation.AudioMediaDetailScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AudioMediaInformationEditViewModelTest {

    private val deleteResult = CompletableDeferred<Result<Unit>>()

    private val aggregate = mockk<PlaylistTrackAggregate>(relaxed = true) {
        every { audioMedia.source } returns "https://youtube.com/watch?v=abc"
        every { audioMedia.audioFile } returns AudioFile.App("/audio/7.mp3")
        every { audioMedia.playbackDuration } returns null
        every { audioMedia.displayImageFileFullPath } returns null
        every { audioMedia.createdTime } returns LocalDateTime(2026, 11, 20, 14, 30)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        // 호스트 JVM 에는 Bundle 구현이 없어 실제 toRoute 는 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(AudioMediaDetailScreenRoute::class, any())
        } returns AudioMediaDetailScreenRoute(audioMediaId = 7)
    }

    @After
    fun tearDown() {
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
        Dispatchers.resetMain()
    }

    private fun createViewModel() = AudioMediaInformationEditViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchAudioMediaDetailFlowUseCase = mockk<FetchAudioMediaDetailFlowUseCase> {
            every { this@mockk.invoke(any()) } returns flowOf(listOf(aggregate))
        },
        fetchAllPlaylistFlowUseCase = mockk<FetchAllPlaylistFlowUseCase> {
            every { this@mockk.invoke() } returns flowOf(emptyList())
        },
        observeHasThumbnailEditUseCase = mockk<ObserveHasThumbnailEditUseCase> {
            every { this@mockk.invoke(any(), any()) } returns flowOf(false)
        },
        fetchMelodyProjectIdByAudioMediaIdFlowUseCase = mockk<FetchMelodyProjectIdByAudioMediaIdFlowUseCase> {
            every { this@mockk.invoke() } returns flowOf(emptyMap())
        },
        updateAudioMediaUseCase = mockk(relaxed = true),
        deleteAudioTrackListUseCase = mockk(relaxed = true),
        addAudioMediaListToPlaylistUseCase = mockk(relaxed = true),
        updateAudioMediaImageUseCase = mockk(relaxed = true),
        resetAudioMediaImageUseCase = mockk(relaxed = true),
        fetchImageFileInfoUseCase = mockk(relaxed = true),
        deleteAudioMediaUseCase = mockk<DeleteAudioMediaUseCase> {
            coEvery { this@mockk.invoke(any(), any()) } coAnswers { deleteResult.await() }
        },
    )

    @Test
    fun `파일을 지우면 화면을 떠난다`() = runTest(timeout = 10.seconds) {
        val viewModel = createViewModel()
        deleteResult.complete(Result.success(Unit))

        viewModel.sendIntent(AudioMediaInformationEditIntent.OnClickDeleteAudioMedia)

        assertEquals(AudioMediaInformationEditEvent.OnDeleted, viewModel.eventFlow.first())
    }

    @Test
    fun `파일을 지우지 못하면 화면에 남아 다시 지울 수 있다`() = runTest(timeout = 10.seconds) {
        val viewModel = createViewModel()

        viewModel.sendIntent(AudioMediaInformationEditIntent.OnClickDeleteAudioMedia)
        viewModel.uiState.first { it.isDeleting }
        deleteResult.complete(Result.failure(IllegalStateException()))

        assertTrue(viewModel.eventFlow.first() is AudioMediaInformationEditEvent.ShowToast)
        viewModel.uiState.first { !it.isDeleting }
    }
}
