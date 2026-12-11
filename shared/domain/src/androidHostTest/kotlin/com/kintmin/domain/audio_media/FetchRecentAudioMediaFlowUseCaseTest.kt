package com.kintmin.domain.audio_media

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.usecase.FetchRecentAudioMediaFlowUseCase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class FetchRecentAudioMediaFlowUseCaseTest {

    private val repository = mockk<AudioMediaRepository> {
        every { getRecentlyAddedListFlow(any()) } returns flowOf(emptyList())
        every { getRecentlyLyricsEditedListFlow(any(), any()) } returns flowOf(emptyList())
        every { getRecentlyAudioEditedListFlow(any(), any()) } returns flowOf(emptyList())
    }
    private val useCase = FetchRecentAudioMediaFlowUseCase(repository)

    @Test
    fun `편집은 지금부터 일주일 전까지만 다섯 곡을 묻는다`() = runTest {
        val now = Instant.fromEpochMilliseconds(1_800_000_000_000)

        useCase(now).first()

        verify { repository.getRecentlyAddedListFlow(5) }
        verify { repository.getRecentlyLyricsEditedListFlow(now - 7.days, 5) }
        verify { repository.getRecentlyAudioEditedListFlow(now - 7.days, 5) }
    }
}
