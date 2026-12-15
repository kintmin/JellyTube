package com.kintmin.domain.playlist

import com.kintmin.domain.playlist.model.PlaylistType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistTypeTest {

    @Test
    fun `비밀 곡의 즐겨찾기와 전체도 비밀 계열이라 비밀모드에서만 보인다`() {
        assertEquals(
            setOf(PlaylistType.SECRET, PlaylistType.SECRET_FAVORITE, PlaylistType.SECRET_TOTAL),
            PlaylistType.entries.filter { it.isSecret }.toSet(),
        )
        PlaylistType.entries.filter { it.isSecret }.forEach {
            assertFalse(it.isVisible(isSecretModeEnabled = false))
            assertTrue(it.isVisible(isSecretModeEnabled = true))
        }
        PlaylistType.entries.filterNot { it.isSecret }.forEach {
            assertTrue(it.isVisible(isSecretModeEnabled = false))
        }
    }
}
