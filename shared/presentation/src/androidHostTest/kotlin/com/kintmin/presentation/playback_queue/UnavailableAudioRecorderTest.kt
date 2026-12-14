package com.kintmin.presentation.playback_queue

import com.kintmin.domain.audio_media.usecase.RecordAudioAvailabilityUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UnavailableAudioRecorderTest {

    private val useCase = mockk<RecordAudioAvailabilityUseCase> {
        coEvery { this@mockk(any(), any()) } returns Result.success(Unit)
    }

    @Test
    fun `큐를 한 바퀴 돌도록 열리지 않으면 멈춘다`() = runTest {
        val recorder = UnavailableAudioRecorder(useCase, this)

        assertEquals(listOf(true, true, false), (1..3).map { recorder.onSourceMissing(it, queueSize = 3) })
        advanceUntilIdle()
        coVerify { useCase(2, isAvailable = false) }
    }

    @Test
    fun `한 곡이라도 재생되면 다시 센다`() = runTest {
        val recorder = UnavailableAudioRecorder(useCase, this)

        recorder.onSourceMissing(1, queueSize = 2)
        recorder.onReady(2)

        assertEquals(true, recorder.onSourceMissing(1, queueSize = 2))
        advanceUntilIdle()
        coVerify { useCase(2, isAvailable = true) }
    }
}
