package com.kintmin.domain.audio_media.usecase

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlacement
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_track.model.AddedAudioTrack
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.testPlaylist
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.playlist.usecase.FetchAllPlaylistFlowUseCase
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.secret_mode.usecase.FetchSecretModeEnabledFlowUseCase
import com.kintmin.log.AppLog
import com.kintmin.log.LogTag
import com.kintmin.log.model.DebugLog
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceOwnedAudioMediaOnDownloadUseCaseTest {

    private val url = "https://www.youtube.com/watch?v=a"
    private val total = 1
    private val uncategorized = 2
    private val mine = 3
    private val other = 4
    private val secretPlaylist = 5
    private val secretTotal = 6
    private val playlists = listOf(
        testPlaylist(total, PlaylistType.TOTAL),
        testPlaylist(uncategorized, PlaylistType.UNCATEGORIZED),
        testPlaylist(mine, PlaylistType.USER),
        testPlaylist(other, PlaylistType.USER),
        testPlaylist(secretPlaylist, PlaylistType.SECRET),
        testPlaylist(secretTotal, PlaylistType.SECRET_TOTAL),
    )
    private var linked = listOf<Int>()
    private var secretIds = listOf<Int>()
    private val secretModeEnabled = MutableStateFlow(false)
    private val debugLogs = mutableListOf<DebugLog>()

    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { getAudioMediaListIncludingSecret() } returns Result.success(
            listOf(mockk<AudioMedia> {
                every { id } returns 7
                every { name } returns "밤편지"
                every { source } returns "https://youtu.be/a?si=x"
            }),
        )
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        every { getPlaylistIdListFlow(7) } answers { flowOf(linked) }
        every { getSecretAudioMediaIdListFlow() } answers { flowOf(secretIds) }
        every { getShouldInsertAtTopOnDownloadFlow() } returns flowOf(true)
        coEvery { addCustomAudioTrack(any(), any(), any()) } returns Result.success(AddedAudioTrack(0))
        coEvery { releaseFromSecretAndAddTrack(any(), any(), any()) } returns Result.success(Unit)
    }
    private val playlistRepository = mockk<PlaylistRepository> {
        every { getGeneralPlaylistFlow() } returns flowOf(playlists.filterNot { it.type.isSecret })
        every { getSecretPlaylistFlow() } returns flowOf(playlists.filter { it.type.isSecret })
    }
    private val secretModeRepository = mockk<SecretModeRepository> {
        every { isEnabledFlow } returns secretModeEnabled
    }
    private val appLog = mockk<AppLog>(relaxed = true) {
        val captured = slot<DebugLog>()
        every { sendDebugLog(capture(captured)) } answers { debugLogs += captured.captured }
    }

    private suspend fun place(downloadUrl: String = url, target: Int? = mine, confirmed: Boolean = false) =
        PlaceOwnedAudioMediaOnDownloadUseCase(
            audioMediaRepository, audioTrackRepository,
            FetchAllPlaylistFlowUseCase(playlistRepository, FetchSecretModeEnabledFlowUseCase(secretModeRepository)),
            secretModeRepository, appLog,
        )(downloadUrl, target, confirmed)

    private fun verifyNothingWritten() {
        coVerify(exactly = 0) { audioTrackRepository.addCustomAudioTrack(any(), any(), any()) }
        coVerify(exactly = 0) { audioTrackRepository.releaseFromSecretAndAddTrack(any(), any(), any()) }
    }

    @Test
    fun `받은 적 없는 곡이면 받기로 넘기도록 자리가 없다`() = runTest {
        assertNull(place(downloadUrl = "https://www.youtube.com/watch?v=b").getOrThrow())
    }

    @Test
    fun `이미 있는 곡은 호스트와 꼬리가 달라도 받을 곳에 맨 위 설정을 따라 담는다`() = runTest {
        linked = listOf(total, other)

        val result = place(downloadUrl = "https://m.youtube.com/watch?v=a&pp=y").getOrThrow()

        assertTrue(result is OwnedAudioMediaPlacement.Added)
        coVerify { audioTrackRepository.addCustomAudioTrack(mine, listOf(7), true) }
    }

    @Test
    fun `받을 곳에 이미 있으면 담지 않는다`() = runTest {
        linked = listOf(total, mine)

        assertEquals(OwnedAudioMediaPlacement.AlreadyInTarget("p$mine"), place().getOrThrow())
        verifyNothingWritten()
    }

    @Test
    fun `미분류로 받으려는데 이미 내 플레이리스트에 있으면 담지 않고 그곳을 알린다`() = runTest {
        linked = listOf(total, mine)

        assertEquals(OwnedAudioMediaPlacement.AlreadyClassified(listOf("p$mine")), place(target = uncategorized).getOrThrow())
        verifyNothingWritten()
    }

    @Test
    fun `비밀모드가 꺼져 있으면 비밀 곡은 건드리지 않고 주소를 가려 로그에 남긴다`() = runTest {
        linked = listOf(secretPlaylist, secretTotal)
        secretIds = listOf(7)

        assertEquals(OwnedAudioMediaPlacement.SecretLocked, place().getOrThrow())
        verifyNothingWritten()
        val log = debugLogs.single()
        assertEquals(LogTag.DOWNLOAD, log.tag)
        assertFalse(log.message.contains(url))
    }

    @Test
    fun `비밀모드가 꺼져 있으면 저장된 받을 곳이 비밀 플레이리스트여도 비밀에 담지 않는다`() = runTest {
        linked = listOf(total, mine)

        place(target = secretPlaylist).getOrThrow()

        coVerify(exactly = 0) { audioTrackRepository.addCustomAudioTrack(secretPlaylist, any(), any()) }
    }

    @Test
    fun `비밀모드가 켜져 있어도 비밀 곡은 묻기 전에 드러난 곳에 담지 않는다`() = runTest {
        linked = listOf(secretPlaylist, secretTotal)
        secretIds = listOf(7)
        secretModeEnabled.value = true

        assertEquals(
            OwnedAudioMediaPlacement.NeedsSecretRelease("밤편지", listOf("p$secretPlaylist"), "p$mine"),
            place().getOrThrow(),
        )
        verifyNothingWritten()
    }

    @Test
    fun `비밀에서 빼기로 고르면 비밀에서 빼 받을 곳에 담고 로그에 남긴다`() = runTest {
        linked = listOf(secretPlaylist, secretTotal)
        secretIds = listOf(7)
        secretModeEnabled.value = true

        val result = place(target = uncategorized, confirmed = true).getOrThrow()

        assertTrue((result as OwnedAudioMediaPlacement.Added).isReleasedFromSecret)
        coVerify { audioTrackRepository.releaseFromSecretAndAddTrack(uncategorized, listOf(7), true) }
        assertEquals(LogTag.DOWNLOAD, debugLogs.single().tag)
    }

    @Test
    fun `비밀모드가 켜져 있어도 일반 곡은 묻기 전에 비밀 플레이리스트에 담지 않는다`() = runTest {
        linked = listOf(total, mine)
        secretModeEnabled.value = true

        assertEquals(OwnedAudioMediaPlacement.NeedsSecretMove("밤편지", "p$secretPlaylist"), place(target = secretPlaylist).getOrThrow())
        verifyNothingWritten()
    }

    @Test
    fun `일반 곡을 비밀에 담기로 고르면 비밀 플레이리스트에 담는다`() = runTest {
        linked = listOf(total, mine)
        secretModeEnabled.value = true

        assertTrue(place(target = secretPlaylist, confirmed = true).getOrThrow() is OwnedAudioMediaPlacement.Added)
        coVerify { audioTrackRepository.addCustomAudioTrack(secretPlaylist, listOf(7), true) }
    }

    @Test
    fun `비밀 곡을 비밀 플레이리스트로 받으면 비밀에서 빼지 않고 담는다`() = runTest {
        linked = listOf(secretTotal)
        secretIds = listOf(7)
        secretModeEnabled.value = true

        place(target = secretPlaylist).getOrThrow()

        coVerify { audioTrackRepository.addCustomAudioTrack(secretPlaylist, listOf(7), true) }
        coVerify(exactly = 0) { audioTrackRepository.releaseFromSecretAndAddTrack(any(), any(), any()) }
    }

    @Test
    fun `비밀 곡인지 확인하지 못하면 담지 않고 실패한다`() = runTest {
        every { audioTrackRepository.getSecretAudioMediaIdListFlow() } returns flow { throw IllegalStateException("db") }

        assertTrue(place().isFailure)
        verifyNothingWritten()
    }
}
