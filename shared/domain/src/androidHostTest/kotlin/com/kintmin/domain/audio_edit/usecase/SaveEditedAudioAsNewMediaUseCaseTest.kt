package com.kintmin.domain.audio_edit.usecase

import com.kintmin.domain.audio_edit.model.AudioEditPart
import com.kintmin.domain.audio_edit.model.BlankEditedAudioName
import com.kintmin.domain.audio_edit.repository.AudioEditRepository
import com.kintmin.domain.audio_track.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.usecase.FetchDownloadTargetPlaylistsFlowUseCase
import com.kintmin.log.AppLog
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class SaveEditedAudioAsNewMediaUseCaseTest {

    private companion object {

        const val AUDIO_MEDIA_ID = 1
    }

    private val audioEditRepository: AudioEditRepository = mockk()
    private val fetchShouldInsertAtTopOnDownloadFlowUseCase: FetchShouldInsertAtTopOnDownloadFlowUseCase = mockk()
    private val fetchDownloadTargetPlaylistsFlowUseCase: FetchDownloadTargetPlaylistsFlowUseCase = mockk()
    private val appLog: AppLog = mockk(relaxed = true)

    private val useCase = SaveEditedAudioAsNewMediaUseCase(
        audioEditRepository = audioEditRepository,
        fetchShouldInsertAtTopOnDownloadFlowUseCase = fetchShouldInsertAtTopOnDownloadFlowUseCase,
        fetchDownloadTargetPlaylistsFlowUseCase = fetchDownloadTargetPlaylistsFlowUseCase,
        appLog = appLog,
    )

    private val parts = listOf(AudioEditPart.Audio(startMs = 0, endMs = 1_000))

    @Before
    fun setup() {
        every { audioEditRepository.reserveSaving(any()) } returns true
        every { audioEditRepository.releaseSaving(any()) } just Runs
    }

    @Test
    fun `이름이 비어 실패해도 저장 중 표시를 푼다`() = runTest {
        val result = useCase(audioMediaId = AUDIO_MEDIA_ID, parts = parts, name = " ")

        assertTrue(result.exceptionOrNull() is BlankEditedAudioName)
        verify(exactly = 1) { audioEditRepository.releaseSaving(AUDIO_MEDIA_ID) }
    }

    @Test
    fun `저장된 값이 아니라 지금 고를 수 있는 받을 곳에 넣는다`() = runTest {
        every { fetchDownloadTargetPlaylistsFlowUseCase() } returns flowOf(DownloadTargetPlaylists(2, emptyList()))
        every { fetchShouldInsertAtTopOnDownloadFlowUseCase() } returns flowOf(false)
        coEvery { audioEditRepository.saveEditedAudioAsNewMedia(any(), any(), any(), any(), any()) } returns Result.failure(Exception())

        useCase(audioMediaId = AUDIO_MEDIA_ID, parts = parts, name = "편집본")

        coVerify { audioEditRepository.saveEditedAudioAsNewMedia(any(), any(), any(), playlistIdOnDownload = 2, any()) }
    }

    @Test
    fun `설정을 읽다 예외가 나도 저장 중 표시를 푼다`() = runTest {
        every { fetchDownloadTargetPlaylistsFlowUseCase() } throws IllegalStateException("설정 읽기 실패")

        try {
            useCase(audioMediaId = AUDIO_MEDIA_ID, parts = parts, name = "편집본")
            fail("예외가 전달되어야 한다")
        } catch (e: IllegalStateException) {
            verify(exactly = 1) { audioEditRepository.releaseSaving(AUDIO_MEDIA_ID) }
        }
    }
}
