package com.kintmin.domain.melody_studio.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.AudioMediaListBySecret
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.melody_studio.model.MelodyProjectSummary
import com.kintmin.domain.melody_studio.repository.MelodyProjectRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SuggestMelodySongNameUseCaseTest {

    private val title = "비 오는 창가"

    private suspend fun suggest(general: List<String> = emptyList(), secret: List<String> = emptyList(), unfinished: List<String> = emptyList()) =
        SuggestMelodySongNameUseCase(
            mockk<AudioMediaRepository> {
                every { getAudioMediaListBySecretFlow() } returns flowOf(AudioMediaListBySecret(general.map(::song), secret.map(::song)))
            },
            mockk<MelodyProjectRepository> { every { observeProjects() } returns flowOf(unfinished.map(::project)) },
        )(title)

    private fun song(songName: String) = mockk<AudioMedia> { every { name } returns songName }

    private fun project(projectName: String) = mockk<MelodyProjectSummary> { every { name } returns projectName }

    @Test
    fun `이미 곡으로 저장했거나 아직 저장하지 않은 것과 이름이 겹치지 않는다`() = runTest {
        assertNotEquals(title, suggest(general = listOf(title)))
        assertNotEquals(title, suggest(unfinished = listOf(title)))
    }

    @Test
    fun `비밀 곡과 이름이 겹쳐도 그 곡이 있다는 것을 드러내지 않는다`() = runTest {
        assertEquals(suggest(), suggest(secret = listOf(title)))
    }
}
