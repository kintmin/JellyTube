package com.kintmin.domain.secret_mode.usecase

import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.testPlaylist
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.model.SecretModeEndReason
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.log.AppLog
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

class EndSecretModeUseCaseTest {

    private val secretModeRepository: SecretModeRepository = mockk {
        coEvery { setEnabled(any()) } just Runs
        every { isEnabledFlow } returns MutableStateFlow(true)
    }
    private val audioTrackRepository: AudioTrackRepository = mockk {
        coEvery { updatePlaylistIdOnDownload(any()) } returns Result.success(Unit)
    }
    private val playlistRepository: PlaylistRepository = mockk {
        every { getGeneralPlaylistFlow() } returns flowOf(listOf(testPlaylist(2, PlaylistType.UNCATEGORIZED), testPlaylist(4, PlaylistType.USER)))
        every { getSecretPlaylistFlow() } returns flowOf(listOf(testPlaylist(5, PlaylistType.SECRET)))
    }
    private val appLog: AppLog = mockk(relaxed = true)
    private val useCase = EndSecretModeUseCase(secretModeRepository, audioTrackRepository, playlistRepository, appLog)

    @Test
    fun `다운로드 대상이 비밀 플레이리스트면 미분류로 되돌린다`() = runTest {
        every { audioTrackRepository.getPlaylistIdOnDownloadFlow() } returns flowOf(5)

        useCase(SecretModeEndReason.USER)

        coVerify { secretModeRepository.setEnabled(false) }
        coVerify { audioTrackRepository.updatePlaylistIdOnDownload(2) }
    }

    @Test
    fun `다운로드 대상이 비밀 플레이리스트가 아니면 그대로 둔다`() = runTest {
        listOf(4, null).forEach { savedId ->
            every { audioTrackRepository.getPlaylistIdOnDownloadFlow() } returns flowOf(savedId)

            useCase(SecretModeEndReason.USER)
        }

        coVerify(exactly = 0) { audioTrackRepository.updatePlaylistIdOnDownload(any()) }
    }

    @Test
    fun `끔 로그에 끈 이유를 싣는다`() = runTest {
        every { audioTrackRepository.getPlaylistIdOnDownloadFlow() } returns flowOf(4)

        useCase(SecretModeEndReason.EXPIRED_ON_RETURN)

        verify { appLog.sendDebugLog(match { SecretModeEndReason.EXPIRED_ON_RETURN.name in it.message }) }
    }

    @Test
    fun `이미 꺼져 있었으면 끔 로그를 남기지 않는다`() = runTest {
        every { secretModeRepository.isEnabledFlow } returns MutableStateFlow(false)
        every { audioTrackRepository.getPlaylistIdOnDownloadFlow() } returns flowOf(4)

        useCase(SecretModeEndReason.USER)

        verify(exactly = 0) { appLog.sendDebugLog(any()) }
    }

    @Test
    fun `미분류로 되돌리지 못하면 로그를 남긴다`() = runTest {
        every { audioTrackRepository.getPlaylistIdOnDownloadFlow() } returns flowOf(5)
        coEvery { audioTrackRepository.updatePlaylistIdOnDownload(any()) } returns Result.failure(Exception("boom"))

        useCase(SecretModeEndReason.USER)

        verify { appLog.sendErrorLog(match { it.throwable?.message == "boom" }) }
    }
}
