package com.kintmin.presentation.playback_queue

import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_track.model.PlaylistTrackAggregate
import com.kintmin.domain.audio_track.usecase.FetchAudioMediaDetailFlowUseCase
import com.kintmin.presentation.port.PlaybackController
import com.kintmin.presentation.port.model.MediaControlData
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshQueuedAudioMediaInfoImplTest {

    private val sent = mutableListOf<MediaControlData>()

    private var queued = true

    private val playbackController = mockk<PlaybackController> {
        every { isQueued(any()) } answers { queued }
        every { tryUpdateMediaInfo(any(), any()) } answers {
            sent += secondArg<MediaControlData>()
            Result.success(Unit)
        }
    }

    private var stored = audioMedia(name = "밤편지", image = "/image/old.webp")

    // 첫 읽기만 느리게 둬서, 따로 읽으면 늦게 끝난 옛 값이 나중에 실리는 순서를 만든다.
    private var reads = 0
    private val fetchAudioMediaDetail = mockk<FetchAudioMediaDetailFlowUseCase> {
        every { this@mockk.invoke(any()) } answers {
            val readNow = ++reads
            flow {
                val snapshot = stored
                if (readNow == 1) delay(100)
                emit(listOf(aggregate(snapshot)))
            }
        }
    }

    private fun TestScope.refresher() = RefreshQueuedAudioMediaInfoImpl(
        playbackController = playbackController,
        fetchAudioMediaDetailFlowUseCase = fetchAudioMediaDetail,
        // backgroundScope 의 일은 advanceUntilIdle 이 기다리지 않는다.
        scope = CoroutineScope(StandardTestDispatcher(testScheduler)),
    )

    @Test
    fun `저장소의 새 제목과 그림을 큐에 싣는다`() = runTest(StandardTestDispatcher()) {
        val refresher = refresher()
        stored = audioMedia(name = "고친 제목", image = "/image/new.webp")

        refresher(AUDIO_MEDIA_ID)
        advanceUntilIdle()

        assertEquals("고친 제목", sent.single().mediaTitle)
        assertEquals("/image/new.webp", sent.single().mediaArtworkFileUri)
    }

    @Test
    fun `앞선 읽기가 늦게 끝나도 마지막 저장의 값이 큐에 남는다`() = runTest(StandardTestDispatcher()) {
        val refresher = refresher()

        stored = audioMedia(name = "고친 제목", image = "/image/old.webp")
        refresher(AUDIO_MEDIA_ID)
        runCurrent()
        stored = audioMedia(name = "고친 제목", artist = "고친 아티스트", image = "/image/old.webp")
        refresher(AUDIO_MEDIA_ID)
        advanceUntilIdle()

        assertEquals("고친 아티스트", sent.last().mediaArtist)
    }

    @Test
    fun `큐에 없는 곡이면 저장소를 읽지 않는다`() = runTest(StandardTestDispatcher()) {
        queued = false
        val refresher = refresher()

        refresher(AUDIO_MEDIA_ID)
        advanceUntilIdle()

        verify(exactly = 0) { fetchAudioMediaDetail.invoke(any()) }
        verify(exactly = 0) { playbackController.tryUpdateMediaInfo(any(), any()) }
    }

    @Test
    fun `어느 플레이리스트에도 없는 곡이면 큐를 건드리지 않는다`() = runTest(StandardTestDispatcher()) {
        every { fetchAudioMediaDetail.invoke(any()) } returns flowOf(emptyList())
        val refresher = refresher()

        refresher(AUDIO_MEDIA_ID)
        advanceUntilIdle()

        verify(exactly = 0) { playbackController.tryUpdateMediaInfo(any(), any()) }
    }

    private fun audioMedia(name: String, artist: String = "아이유", image: String) = AudioMedia(
        id = AUDIO_MEDIA_ID,
        source = "",
        name = name,
        artist = artist,
        description = "",
        audioDuration = 222.seconds,
        audioFile = AudioFile.App("/audio/7.mp3"),
        imageFileFullPath = image,
        createdTime = LocalDateTime(2026, 11, 20, 14, 30),
    )

    private fun aggregate(audioMedia: AudioMedia) = mockk<PlaylistTrackAggregate> {
        every { this@mockk.audioMedia } returns audioMedia
    }

    private companion object {
        const val AUDIO_MEDIA_ID = 7
    }
}
