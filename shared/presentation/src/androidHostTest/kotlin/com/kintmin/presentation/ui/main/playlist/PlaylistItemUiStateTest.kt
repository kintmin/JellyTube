package com.kintmin.presentation.ui.main.playlist

import com.kintmin.domain.playlist.model.PlaylistType
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistItemUiStateTest {

    private val openSystemTypes = PlaylistType.entries.filter { it.isSystem && !it.isSecret }

    private fun visibleTypes(audioMediaCount: Int) = openSystemTypes
        .filterNot { PlaylistItemUiState.getMock(type = it).copy(audioMediaCount = audioMediaCount).isHiddenInLibrary }
        .toSet()

    @Test
    fun `비어 있으면 전체와 즐겨찾기만 라이브러리에 남는다`() {
        assertEquals(setOf(PlaylistType.TOTAL, PlaylistType.FAVORITE), visibleTypes(audioMediaCount = 0))
    }

    @Test
    fun `곡이 있으면 모두 라이브러리에 나온다`() {
        assertEquals(openSystemTypes.toSet(), visibleTypes(audioMediaCount = 1))
    }
}
