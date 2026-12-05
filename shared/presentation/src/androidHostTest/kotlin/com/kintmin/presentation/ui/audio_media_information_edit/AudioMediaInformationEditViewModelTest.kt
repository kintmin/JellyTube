package com.kintmin.presentation.ui.audio_media_information_edit

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.usecase.ResetAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaImageUseCase
import com.kintmin.domain.audio_media.usecase.UpdateAudioMediaUseCase
import com.kintmin.domain.audio_track.model.AudioTrack
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.model.MediaControlData
import com.kintmin.presentation.ui.audio_media_detail.navigation.AudioMediaDetailScreenRoute
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AudioMediaInformationEditViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val stored = MutableStateFlow(listOf(aggregate(audioMedia())))

    private val playbackController: PlaybackController = mockk(relaxed = true)

    private val updateAudioMediaImageUseCase: UpdateAudioMediaImageUseCase = mockk {
        coEvery { this@mockk.invoke(any(), any()) } answers {
            stored.update { list -> list.map { it.copy(audioMedia = it.audioMedia.copy(customImageFileFullPath = "/image/new.webp")) } }
            Result.success(Unit)
        }
    }

    private val resetAudioMediaImageUseCase: ResetAudioMediaImageUseCase = mockk {
        coEvery { this@mockk.invoke(any()) } returns Result.failure(IllegalStateException())
    }

    private val updateAudioMediaUseCase: UpdateAudioMediaUseCase = mockk {
        coEvery { this@mockk.invoke(id = any(), name = any(), artist = any(), description = any()) } answers {
            val name = secondArg<String?>()
            stored.update { list -> list.map { it.copy(audioMedia = it.audioMedia.copy(name = name ?: it.audioMedia.name)) } }
            Result.success(Unit)
        }
    }

    private fun viewModel() = AudioMediaInformationEditViewModel(
        savedStateHandle = SavedStateHandle(),
        fetchAudioMediaDetailFlowUseCase = mockk<FetchAudioMediaDetailFlowUseCase> {
            every { this@mockk.invoke(any()) } returns stored
        },
        fetchAllPlaylistFlowUseCase = mockk(relaxed = true),
        observeHasThumbnailEditUseCase = mockk(relaxed = true),
        updateAudioMediaUseCase = updateAudioMediaUseCase,
        deleteAudioTrackListUseCase = mockk(relaxed = true),
        addAudioMediaListToPlaylistUseCase = mockk(relaxed = true),
        updateAudioMediaImageUseCase = updateAudioMediaImageUseCase,
        resetAudioMediaImageUseCase = resetAudioMediaImageUseCase,
        playbackController = playbackController,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        // 라우트 역직렬화가 android.os.Bundle 을 거쳐 호스트 테스트의 스텁에서 터진다.
        mockkStatic("androidx.navigation.SavedStateHandleKt")
        every {
            any<SavedStateHandle>().toRoute(AudioMediaDetailScreenRoute::class, any())
        } returns AudioMediaDetailScreenRoute(AUDIO_MEDIA_ID)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic("androidx.navigation.SavedStateHandleKt")
    }

    @Test
    fun `사진을 바꾸면 재생 큐의 그림도 새 사진으로 바뀐다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        val sent = slot<MediaControlData>()
        every { playbackController.tryUpdateMediaInfo(AUDIO_MEDIA_ID, capture(sent)) } returns Result.success(Unit)

        viewModel.sendIntent(AudioMediaInformationEditIntent.OnPickAudioMediaImage(byteArrayOf(1)))
        advanceUntilIdle()

        assertEquals("/image/new.webp", sent.captured.mediaArtworkFileUri)
    }

    @Test
    fun `이름을 바꾸면 재생 큐의 제목도 바뀐다`() = runTest(dispatcher) {
        val viewModel = viewModel()
        val sent = slot<MediaControlData>()
        every { playbackController.tryUpdateMediaInfo(AUDIO_MEDIA_ID, capture(sent)) } returns Result.success(Unit)

        viewModel.sendIntent(AudioMediaInformationEditIntent.OnAudioMediaNameChanged("새 제목"))
        advanceUntilIdle()

        assertEquals("새 제목", sent.captured.mediaTitle)
    }

    @Test
    fun `저장에 실패하면 재생 큐를 건드리지 않는다`() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.sendIntent(AudioMediaInformationEditIntent.OnClickResetAudioMediaImage)
        advanceUntilIdle()

        verify(exactly = 0) { playbackController.tryUpdateMediaInfo(any(), any()) }
    }

    private fun audioMedia() = AudioMedia(
        id = AUDIO_MEDIA_ID,
        source = "",
        name = "밤편지",
        artist = "아이유",
        description = "",
        audioDuration = 222.seconds,
        audioFileFullPath = "/audio/7.mp3",
        imageFileFullPath = "/image/old.webp",
        createdTime = CREATED_TIME,
    )

    private fun aggregate(audioMedia: AudioMedia) = PlaylistTrackAggregate(
        audioMedia = audioMedia,
        playlist = Playlist(
            id = 3,
            name = "전체",
            description = "",
            audioMediaCount = 1,
            playTimeDuration = 222.seconds,
            createdTime = CREATED_TIME,
            imageFileFullPath = null,
            isCustomImage = false,
            sequence = 0,
            type = PlaylistType.USER,
        ),
        audioTrack = AudioTrack(
            audioMediaId = AUDIO_MEDIA_ID,
            playlistId = 3,
            trackSequence = 0,
            trackAddedTime = CREATED_TIME,
        ),
    )

    private companion object {
        const val AUDIO_MEDIA_ID = 7
        val CREATED_TIME = LocalDateTime(2026, 11, 20, 14, 30)
    }
}
