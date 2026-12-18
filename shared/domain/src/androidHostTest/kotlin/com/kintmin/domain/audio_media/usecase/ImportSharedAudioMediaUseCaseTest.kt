package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AddedAudioMedia
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.usecase.FetchShouldInsertAtTopOnDownloadFlowUseCase
import com.kintmin.domain.playlist.model.DownloadTargetPlaylists
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ImportSharedAudioMediaUseCaseTest {

    private val audioMediaRepository: AudioMediaRepository = mockk()
    private val playlistRepository: PlaylistRepository = mockk {
        coEvery { getPlaylist(RESOLVED_ID) } returns Result.success(mockk { every { type } returns PlaylistType.USER })
    }
    private val appLog: AppLog = mockk(relaxed = true)
    private val useCase = ImportSharedAudioMediaUseCase(
        audioMediaRepository = audioMediaRepository,
        fetchShouldInsertAtTopOnDownloadFlowUseCase = mockk { every { this@mockk() } returns flowOf(false) },
        fetchDownloadTargetPlaylistsFlowUseCase = mockk { every { this@mockk() } returns flowOf(DownloadTargetPlaylists(RESOLVED_ID, emptyList())) },
        playlistRepository = playlistRepository,
        appLog = appLog,
    )

    @Test
    fun `들여오면 곡 id 와 이름을 남긴다`() = runTest {
        val result: AddedAudioMedia = mockk { every { audioMedia.id } returns 7; every { audioMedia.name } returns "song" }
        coEvery { audioMediaRepository.importSharedAudio(any(), any(), any()) } returns Result.success(result)

        useCase("content://a")

        verify { appLog.sendDebugLog(match { "7" in it.message && "song" in it.message }) }
        verify(exactly = 0) { appLog.sendErrorLog(any()) }
    }

    @Test
    fun `고른 곳이 없으면 저장된 값이 아니라 지금 고를 수 있는 받을 곳에 들인다`() = runTest {
        coEvery { audioMediaRepository.importSharedAudio(any(), any(), any()) } returns Result.failure(Exception("boom"))

        useCase("content://a")

        coVerify { audioMediaRepository.importSharedAudio("content://a", RESOLVED_ID, any()) }
    }

    @Test
    fun `실패하면 주소와 원인을 남긴다`() = runTest {
        coEvery { audioMediaRepository.importSharedAudio(any(), any(), any()) } returns Result.failure(Exception("boom"))

        useCase("content://a")

        verify { appLog.sendErrorLog(match { "content://a" in it.message && it.throwable?.message == "boom" }) }
    }

    @Test
    fun `비밀 플레이리스트로 들여오면 이름과 주소를 가린다`() = runTest {
        coEvery { playlistRepository.getPlaylist(9) } returns Result.success(mockk { every { type } returns PlaylistType.SECRET })
        val result: AddedAudioMedia = mockk { every { audioMedia.id } returns 7; every { audioMedia.name } returns "song" }
        coEvery { audioMediaRepository.importSharedAudio(any(), any(), any()) } returns Result.success(result)

        useCase("content://a", playlistIdOverride = 9)

        verify { appLog.sendDebugLog(any()) }
        verify(inverse = true) { appLog.sendDebugLog(match { "song" in it.message }) }
    }

    private companion object {
        const val RESOLVED_ID = 2
    }
}
