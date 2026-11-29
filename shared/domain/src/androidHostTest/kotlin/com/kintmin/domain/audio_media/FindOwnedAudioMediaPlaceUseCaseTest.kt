package com.kintmin.domain.audio_media

import com.kintmin.domain.audio_media.model.AudioMedia
import com.kintmin.domain.audio_media.model.OwnedAudioMediaPlace
import com.kintmin.domain.audio_media.repository.AudioMediaRepository
import com.kintmin.domain.audio_media.usecase.FindOwnedAudioMediaPlaceUseCase
import com.kintmin.domain.audio_track.repository.AudioTrackRepository
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.secret_mode.repository.SecretModeRepository
import com.kintmin.domain.testPlaylist
import com.kintmin.log.AppLog
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FindOwnedAudioMediaPlaceUseCaseTest {

    private val url = "https://www.youtube.com/watch?v=a"
    private val playlists = listOf(
        testPlaylist(1, PlaylistType.TOTAL),
        testPlaylist(2, PlaylistType.UNCATEGORIZED),
        testPlaylist(3, PlaylistType.USER),
        testPlaylist(4, PlaylistType.USER),
        testPlaylist(5, PlaylistType.SECRET),
        testPlaylist(6, PlaylistType.SECRET_TOTAL),
    )
    private var linked = listOf<Int>()
    private var secretIds = listOf<Int>()
    private val secretModeEnabled = MutableStateFlow(false)

    private val audioMediaRepository = mockk<AudioMediaRepository> {
        coEvery { getAudioMediaBySource(url) } returns Result.success(mockk<AudioMedia> { every { id } returns 7 })
        coEvery { getAudioMediaBySource(neq(url)) } returns Result.failure(NoSuchElementException())
    }
    private val audioTrackRepository = mockk<AudioTrackRepository> {
        every { getPlaylistIdListFlow(7) } answers { flowOf(linked) }
        every { getSecretAudioMediaIdListFlow() } answers { flowOf(secretIds) }
    }
    private val playlistRepository = mockk<PlaylistRepository> {
        every { getAllPlaylistFlow() } returns flowOf(playlists)
    }
    private val secretModeRepository = mockk<SecretModeRepository> {
        every { isEnabledFlow } returns secretModeEnabled
    }

    private suspend fun find(downloadUrl: String = url, target: Int? = null) = FindOwnedAudioMediaPlaceUseCase(
        audioMediaRepository, audioTrackRepository, playlistRepository, secretModeRepository, mockk<AppLog>(relaxed = true),
    )(downloadUrl, target).getOrThrow()

    @Test
    fun `받은 적 없는 주소면 자리가 없다`() = runTest {
        assertNull(find(downloadUrl = "https://www.youtube.com/watch?v=b"))
    }

    @Test
    fun `전체를 빼고 목록 순서대로 알린다`() = runTest {
        linked = listOf(1, 4, 3)

        assertEquals(OwnedAudioMediaPlace.Playlists(listOf("p3", "p4")), find())
    }

    @Test
    fun `받을 곳에 이미 있으면 그곳을 맨 앞에 둔다`() = runTest {
        linked = listOf(1, 3, 4)

        assertEquals(OwnedAudioMediaPlace.Playlists(listOf("p4", "p3")), find(target = 4))
    }

    @Test
    fun `미분류에만 있으면 미분류를 알린다`() = runTest {
        linked = listOf(1, 2)

        assertEquals(OwnedAudioMediaPlace.Playlists(listOf("p2")), find())
    }

    @Test
    fun `비밀모드가 꺼져 있으면 비밀 곡은 어느 플레이리스트인지 내놓지 않는다`() = runTest {
        linked = listOf(5, 6)
        secretIds = listOf(7)

        assertEquals(OwnedAudioMediaPlace.Secret, find())
    }

    @Test
    fun `비밀모드가 켜져 있으면 비밀 곡도 비밀 전체를 빼고 플레이리스트를 알린다`() = runTest {
        linked = listOf(5, 6)
        secretIds = listOf(7)
        secretModeEnabled.value = true

        assertEquals(OwnedAudioMediaPlace.Playlists(listOf("p5")), find())
    }
}
