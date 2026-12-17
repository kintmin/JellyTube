package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.AudioMediaListBySecret
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FetchVisibleAudioMediaListFlowUseCaseTest {

    private val secretModeEnabled = MutableStateFlow(false)

    private suspend fun visibleIds(): List<Int> {
        val audioMediaRepository = mockk<AudioMediaRepository> {
            every { getAudioMediaListBySecretFlow() } returns flowOf(
                AudioMediaListBySecret(general = listOf(1, 3).map(::audioMedia), secret = listOf(audioMedia(2))),
            )
        }
        val secretModeRepository = mockk<SecretModeRepository> { every { isEnabledFlow } returns secretModeEnabled }
        return FetchVisibleAudioMediaListFlowUseCase(audioMediaRepository, secretModeRepository)()
            .first()
            .map { it.id }
    }

    private fun audioMedia(audioMediaId: Int) = mockk<AudioMedia> { every { id } returns audioMediaId }

    @Test
    fun `비밀모드가 꺼져 있으면 비밀 곡을 내놓지 않는다`() = runTest {
        assertEquals(listOf(1, 3), visibleIds())
    }

    @Test
    fun `비밀모드가 켜져 있으면 비밀 곡도 내놓는다`() = runTest {
        secretModeEnabled.value = true

        assertEquals(listOf(1, 2, 3), visibleIds())
    }
}
