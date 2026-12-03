package com.kintmin.data.youtube

import com.kintmin.data.youtube.model.UnavailableReason
import com.kintmin.data.youtube.model.YoutubePlaylistDto
import com.kintmin.data.youtube.model.YoutubePlaylistEntryDto
import com.kintmin.data.youtube.model.toDomain
import com.kintmin.domain.audio_media.model.DownloadFailureCause
import com.kintmin.domain.youtube.model.YoutubePlaylist
import com.kintmin.domain.youtube.model.YoutubePlaylistEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class YoutubePlaylistDtoTest {

    @Test
    fun `받을 수 없는 영상은 그 원인으로 옮긴다`() {
        val dto = YoutubePlaylistDto(
            "드라이브",
            listOf(
                YoutubePlaylistEntryDto("a", "곡 A", 215, null),
                YoutubePlaylistEntryDto("b", "[Private video]", null, UnavailableReason.PRIVATE),
                YoutubePlaylistEntryDto("c", "[Deleted video]", null, UnavailableReason.DELETED),
                YoutubePlaylistEntryDto("d", "멤버십", 100, UnavailableReason.MEMBERS),
            ),
        )

        assertEquals(
            YoutubePlaylist(
                "드라이브",
                listOf(
                    YoutubePlaylistEntry("a", "곡 A", 215),
                    YoutubePlaylistEntry("b", "[Private video]", null, DownloadFailureCause.PRIVATE),
                    YoutubePlaylistEntry("c", "[Deleted video]", null, DownloadFailureCause.REMOVED),
                    YoutubePlaylistEntry("d", "멤버십", 100, DownloadFailureCause.MEMBERS_ONLY),
                ),
            ),
            dto.toDomain(),
        )
    }
}
