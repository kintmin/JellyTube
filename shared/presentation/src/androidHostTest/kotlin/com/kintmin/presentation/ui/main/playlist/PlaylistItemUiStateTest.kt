package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.playlist.model.PlaylistType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistItemUiStateTest {

    private fun total(count: Int) = PlaylistItemUiState.getMock(type = PlaylistType.TOTAL).copy(audioMediaCount = count)

    @Test
    fun `전체가 비었으면 곡이 없다`() {
        assertTrue(listOf(total(0), PlaylistItemUiState.getMock(1)).hasNoAudioMedia())
    }

    @Test
    fun `전체에 곡이 있으면 곡이 없지 않다`() {
        assertFalse(listOf(total(3)).hasNoAudioMedia())
    }

    @Test
    fun `라이브러리를 아직 못 읽었으면 비었다고 하지 않는다`() {
        assertFalse(emptyList<PlaylistItemUiState>().hasNoAudioMedia())
    }
}
