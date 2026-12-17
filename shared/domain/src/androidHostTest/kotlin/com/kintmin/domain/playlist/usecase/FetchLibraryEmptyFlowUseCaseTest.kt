package com.kintmin.domain.playlist.usecase

import com.kintmin.domain.playlist.model.Playlist
import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.repository.PlaylistRepository
import com.kintmin.domain.playlist.model.testPlaylist
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FetchLibraryEmptyFlowUseCaseTest {

    private suspend fun libraryEmpty(vararg playlists: Playlist): Boolean {
        val repository = mockk<PlaylistRepository> {
            every { getGeneralPlaylistFlow() } returns flowOf(playlists.filterNot { it.type.isSecret })
            every { getSecretPlaylistFlow() } returns flowOf(playlists.filter { it.type.isSecret })
        }
        return FetchLibraryEmptyFlowUseCase(repository)().first()
    }

    @Test
    fun `전체가 비었으면 빈 보관함이다`() = runTest {
        assertTrue(libraryEmpty(testPlaylist(1, PlaylistType.TOTAL), testPlaylist(2, PlaylistType.SECRET_TOTAL)))
    }

    @Test
    fun `비밀 곡만 있으면 빈 보관함이다`() = runTest {
        assertTrue(
            libraryEmpty(testPlaylist(1, PlaylistType.TOTAL), testPlaylist(2, PlaylistType.SECRET_TOTAL, audioMediaCount = 3)),
        )
    }

    @Test
    fun `전체에 곡이 있으면 빈 보관함이 아니다`() = runTest {
        assertFalse(libraryEmpty(testPlaylist(1, PlaylistType.TOTAL, audioMediaCount = 1)))
    }

    @Test
    fun `재생목록을 아직 읽지 않았으면 비었다고 하지 않는다`() = runTest {
        assertFalse(libraryEmpty())
    }
}
