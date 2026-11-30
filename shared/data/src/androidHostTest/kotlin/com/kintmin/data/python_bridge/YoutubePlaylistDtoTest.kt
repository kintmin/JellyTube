package com.kintmin.data.python_bridge

import com.kintmin.data.python_bridge.model.parseYoutubePlaylist
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.youtube.model.YoutubePlaylist
import com.kintmin.domain.youtube.model.YoutubePlaylistEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class YoutubePlaylistDtoTest {

    @Test
    fun `소수 길이와 빠진 길이, 받을 수 없는 영상과 그 원인을 읽는다`() {
        val json = """
            {"title": "드라이브", "entries": [
              {"id": "a", "title": "곡 A", "duration": 215.0, "available": true},
              {"id": "b", "title": "[Private video]", "duration": null, "available": false, "unavailable_reason": "private", "extra": 1},
              {"id": "c", "title": "[Deleted video]", "available": false, "unavailable_reason": "deleted"},
              {"id": "d", "title": "멤버십", "available": false, "unavailable_reason": "members"}
            ]}
        """.trimIndent()

        assertEquals(
            YoutubePlaylist(
                "드라이브",
                listOf(
                    YoutubePlaylistEntry("a", "곡 A", 215),
                    YoutubePlaylistEntry("b", "[Private video]", null, DownloadFailureCause.PRIVATE),
                    YoutubePlaylistEntry("c", "[Deleted video]", null, DownloadFailureCause.REMOVED),
                    YoutubePlaylistEntry("d", "멤버십", null, DownloadFailureCause.MEMBERS_ONLY),
                ),
            ),
            parseYoutubePlaylist(json),
        )
    }
}
