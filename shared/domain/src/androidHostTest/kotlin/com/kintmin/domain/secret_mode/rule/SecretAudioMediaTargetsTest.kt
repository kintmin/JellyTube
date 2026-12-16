package com.kintmin.domain.secret_mode.rule

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.domain.playlist.model.testPlaylist
import org.junit.Assert.assertEquals
import org.junit.Test

class SecretAudioMediaTargetsTest {

    private val playlists = listOf(
        testPlaylist(1, PlaylistType.USER),
        testPlaylist(2, PlaylistType.SECRET),
        testPlaylist(3, PlaylistType.FAVORITE),
    )

    @Test
    fun `비밀 곡은 비밀 플레이리스트에만 담을 수 있다`() {
        assertEquals(listOf(2), playlists.addableTargetsFor(listOf(PlaylistType.SECRET_TOTAL, PlaylistType.SECRET)).map { it.id })
    }

    @Test
    fun `일반 곡은 고를 수 있는 곳을 줄이지 않는다`() {
        assertEquals(listOf(1, 2, 3), playlists.addableTargetsFor(listOf(PlaylistType.TOTAL, PlaylistType.USER)).map { it.id })
    }
}
