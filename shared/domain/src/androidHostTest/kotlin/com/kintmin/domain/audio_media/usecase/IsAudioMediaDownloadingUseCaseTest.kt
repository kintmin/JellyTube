package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.rule.SourceKey
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IsAudioMediaDownloadingUseCaseTest {

    private val reserved = SourceKey.of("https://www.youtube.com/watch?v=a")
    private val useCase = IsAudioMediaDownloadingUseCase(
        mockk<AudioMediaRepository> { every { isDownloading(any()) } answers { firstArg<String>() == reserved } },
    )

    @Test
    fun `받기가 잡아 둔 것과 같은 영상이면 주소 모양이 달라도 받는 중이다`() {
        assertTrue(useCase("https://youtu.be/a?si=x"))
        assertFalse(useCase("https://www.youtube.com/watch?v=b"))
    }
}
