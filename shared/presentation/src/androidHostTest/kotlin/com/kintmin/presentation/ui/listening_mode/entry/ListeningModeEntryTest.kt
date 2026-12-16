package com.kintmin.presentation.ui.listening_mode.entry

import com.kintmin.domain.audio_track.usecase.FetchAudioMediaListFlowUseCase
import com.kintmin.presentation.port.playback.PlaybackController
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningModeEntryTest {

    private val playlistId = 7

    private fun entry(
        currentPlaylistId: Int?,
        playResult: Result<Unit> = Result.success(Unit),
    ): Pair<ListeningModeEntry, PlaybackController> {
        val controller = mockk<PlaybackController> {
            every { this@mockk.currentPlaylistId } returns currentPlaylistId
            every { playFromPlaylist(any(), any(), any()) } returns playResult
        }
        val fetchList = mockk<FetchAudioMediaListFlowUseCase> {
            every { this@mockk(any()) } returns flowOf(emptyList())
        }
        return ListeningModeEntry(controller, fetchList, mockk(relaxed = true)) to controller
    }

    @Test
    fun `듣고 있는 플레이리스트면 재생을 건드리지 않고 들어간다`() = runTest {
        val (entry, controller) = entry(currentPlaylistId = playlistId)

        assertEquals(ListeningModeEntryResult.ENTER, entry.enter(playlistId, confirmed = false))
        verify(exactly = 0) { controller.playFromPlaylist(any(), any(), any()) }
    }

    @Test
    fun `큐가 비어 있으면 묻지 않고 틀고 들어간다`() = runTest {
        val (entry, controller) = entry(currentPlaylistId = null)

        assertEquals(ListeningModeEntryResult.ENTER, entry.enter(playlistId, confirmed = false))
        verify { controller.playFromPlaylist(playlistId, null, any()) }
    }

    @Test
    fun `다른 플레이리스트가 큐에 있으면 틀기 전에 묻는다`() = runTest {
        val (entry, controller) = entry(currentPlaylistId = 3)

        assertEquals(ListeningModeEntryResult.ASK, entry.enter(playlistId, confirmed = false))
        verify(exactly = 0) { controller.playFromPlaylist(any(), any(), any()) }
    }

    @Test
    fun `확인하면 다른 플레이리스트를 덮고 들어간다`() = runTest {
        val (entry, controller) = entry(currentPlaylistId = 3)

        assertEquals(ListeningModeEntryResult.ENTER, entry.enter(playlistId, confirmed = true))
        verify { controller.playFromPlaylist(playlistId, null, any()) }
    }

    @Test
    fun `재생을 시작하지 못하면 들어가지 않는다`() = runTest {
        val (entry, _) = entry(currentPlaylistId = null, playResult = Result.failure(IllegalStateException()))

        assertEquals(ListeningModeEntryResult.FAILED, entry.enter(playlistId, confirmed = false))
    }
}
