package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.AudioMediaListBySecret
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FetchMelodySongCandidatesFlowUseCaseTest {

    private fun song(audioMediaId: Int) = mockk<AudioMedia> { every { id } returns audioMediaId }

    @Test
    fun `비밀 곡과 이 프로젝트로 만든 곡은 재료로 내놓지 않는다`() = runTest {
        val audioMediaRepository = mockk<AudioMediaRepository> {
            every { getAudioMediaListBySecretFlow() } returns flowOf(
                AudioMediaListBySecret(general = listOf(1, 2, 3).map(::song), secret = listOf(song(4))),
            )
        }
        val melodyProjectRepository = mockk<MelodyProjectRepository> {
            every { observeProjectIdByAudioMediaId() } returns flowOf(mapOf(2 to 10, 3 to 11))
        }

        val candidates = FetchMelodySongCandidatesFlowUseCase(audioMediaRepository, melodyProjectRepository)(projectId = 10).first()

        assertEquals(listOf(1, 3), candidates.map { it.id })
    }
}
