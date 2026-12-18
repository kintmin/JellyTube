package com.kintmin.domain.device_transfer.usecase

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.testPlaylist
import com.kintmin.domain.playlist.usecase.FetchAllPlaylistFlowUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FetchShareablePlaylistListFlowUseCaseTest {

    @Test
    fun `모든 곡을 담은 것과 미분류는 골라 보낼 수 없다`() = runTest {
        val all = PlaylistType.entries.mapIndexed { index, type -> testPlaylist(index + 1, type) }
        val fetchAll = mockk<FetchAllPlaylistFlowUseCase>()
        every { fetchAll() } returns flowOf(all)

        val types = FetchShareablePlaylistListFlowUseCase(fetchAll)().first().map { it.type }.toSet()

        assertEquals(
            PlaylistType.entries.toSet() - setOf(PlaylistType.TOTAL, PlaylistType.SECRET_TOTAL, PlaylistType.UNCATEGORIZED),
            types,
        )
    }
}
