package com.kintmin.presentation.ui.playlist_edit.list

import com.kintmin.presentation.ui.playlist_edit.header.PlaylistEditHeaderUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistEditListUiStateTest {

    private fun item(id: Int, isChecked: Boolean, isDeviceAudio: Boolean, source: String) =
        PlaylistEditListItemUiState.getMock(id).copy(isChecked = isChecked, isDeviceAudio = isDeviceAudio, source = source)

    @Test
    fun `고른 곡 중 기기 곡과 다시 받을 수 있는 앱 곡을 따로 센다`() {
        val state = PlaylistEditListUiState(
            headerData = PlaylistEditHeaderUiState(
                id = 1, imageFileFullPath = null, name = "", description = "", audioMediaCount = 0, playTimeDuration = "",
            ),
            audioMediaList = listOf(
                item(1, isChecked = true, isDeviceAudio = true, source = "fileShare://sha256/a"),
                item(2, isChecked = true, isDeviceAudio = false, source = YOUTUBE),
                item(3, isChecked = true, isDeviceAudio = false, source = "fileShare://sha256/b"),
                item(4, isChecked = false, isDeviceAudio = true, source = "fileShare://sha256/c"),
                item(5, isChecked = false, isDeviceAudio = false, source = YOUTUBE),
            ),
        )

        assertEquals(1, state.checkedDeviceCount)
        assertEquals(1, state.checkedRedownloadableCount)
    }

    private companion object {
        const val YOUTUBE = "https://www.youtube.com/watch?v=abc"
    }
}
