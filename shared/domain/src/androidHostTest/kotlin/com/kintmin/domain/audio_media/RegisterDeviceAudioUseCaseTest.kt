package com.kintmin.domain.audio_media

import com.kintmin.domain.audio_media.model.AlreadyDownloadedMedia
import com.kintmin.domain.audio_media.model.DeviceAudioRegistration
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.usecase.RegisterDeviceAudioUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RegisterDeviceAudioUseCaseTest {

    private val audioMediaRepository = mockk<AudioMediaRepository>()
    private val useCase = RegisterDeviceAudioUseCase(
        audioMediaRepository = audioMediaRepository,
        fetchShouldInsertAtTopOnDownloadFlowUseCase = mockk { every { this@mockk() } returns flowOf(false) },
        fetchPlaylistIdOnDownloadFlowUseCase = mockk { every { this@mockk() } returns flowOf(null) },
        playlistRepository = mockk(),
        appLog = mockk(relaxed = true),
    )

    @Test
    fun `고른 파일이 기기 원본으로 풀리면 복사하지 않고 그 원본을 가리킨다`() = runTest {
        coEvery { audioMediaRepository.resolveDeviceAudioUri(PICKED_URI) } returns Result.success(DEVICE_URI)
        coEvery { audioMediaRepository.registerDeviceAudio(DEVICE_URI, any(), any()) } returns
            Result.success(DeviceAudioRegistration.AlreadyExists)

        useCase(PICKED_URI, isPickedFile = true).getOrThrow()

        coVerify(exactly = 0) { audioMediaRepository.importSharedAudio(any(), any(), any()) }
    }

    @Test
    fun `고른 파일이 원본으로 풀리지 않으면 복사로 들이고, 이미 있는 곡이면 건너뛴 것이다`() = runTest {
        coEvery { audioMediaRepository.resolveDeviceAudioUri(PICKED_URI) } returns Result.success(null)
        coEvery { audioMediaRepository.importSharedAudio(PICKED_URI, any(), any()) } returns
            Result.failure(AlreadyDownloadedMedia())

        assertEquals(DeviceAudioRegistration.AlreadyExists, useCase(PICKED_URI, isPickedFile = true).getOrThrow())
        coVerify(exactly = 0) { audioMediaRepository.registerDeviceAudio(any(), any(), any()) }
    }
}

private const val PICKED_URI = "content://com.android.providers.media.documents/document/audio%3A9"
private const val DEVICE_URI = "content://media/external/audio/media/9"
