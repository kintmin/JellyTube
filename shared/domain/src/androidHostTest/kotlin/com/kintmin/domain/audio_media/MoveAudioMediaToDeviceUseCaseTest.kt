package com.kintmin.domain.audio_media

import com.kintmin.domain.audio_media.model.AudioFile
import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.usecase.MoveAudioMediaToDeviceUseCase
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveAudioMediaToDeviceUseCaseTest {

    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { moveAudioToDevice(any()) } returns Result.success(mockk())
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        every { getSecretAudioMediaIdListFlow() } returns flowOf(listOf(SECRET_ID))
    }
    private val useCase = MoveAudioMediaToDeviceUseCase(audioMediaRepository, audioTrackRepository, mockk<AppLog>(relaxed = true))

    @Test
    fun `앱 파일을 가진 곡을 옮긴다`() = runTest {
        assertTrue(useCase(media(1, AudioFile.App("/audio/a.m4a"))).isSuccess)
        coVerify { audioMediaRepository.moveAudioToDevice(1) }
    }

    @Test
    fun `비밀 곡은 옮기지 않는다`() = runTest {
        assertTrue(useCase(media(SECRET_ID, AudioFile.App("/audio/a.m4a"))).isFailure)
        coVerify(exactly = 0) { audioMediaRepository.moveAudioToDevice(any()) }
    }

    @Test
    fun `이미 기기 파일을 가리키는 곡은 옮기지 않는다`() = runTest {
        assertTrue(useCase(media(1, AudioFile.Device("content://media/external/audio/media/1"))).isFailure)
        coVerify(exactly = 0) { audioMediaRepository.moveAudioToDevice(any()) }
    }

    private fun media(id: Int, audioFile: AudioFile) = AudioMedia(
        id = id,
        source = "source",
        name = "곡",
        artist = "",
        description = "",
        audioDuration = null,
        audioFile = audioFile,
        imageFileFullPath = null,
        createdTime = LocalDateTime(2026, 1, 1, 0, 0),
    )
}

private const val SECRET_ID = 9
