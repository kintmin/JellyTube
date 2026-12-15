package com.kintmin.data.local_db

import com.kintmin.data.local_db.model.PlaylistEntity
import com.kintmin.data.local_db.model.clampText
import com.kintmin.domain.playlist.PlaylistTextLimit
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistEntityTextLimitTest {

    @Test
    fun `제목과 설명을 각자의 도메인 상한으로 자른다`() {
        val over = PlaylistTextLimit.MAX_TITLE_LENGTH + PlaylistTextLimit.MAX_DESCRIPTION_LENGTH
        val entity = PlaylistEntity(
            name = "가".repeat(over),
            description = "a".repeat(over),
            audioMediaCount = 3,
            rawPlayTimeDuration = 1000,
            isCustomImage = false,
        )

        val clamped = entity.clampText()

        assertEquals(PlaylistTextLimit.MAX_TITLE_LENGTH, clamped.name.length)
        assertEquals(PlaylistTextLimit.MAX_DESCRIPTION_LENGTH, clamped.description.length)
    }
}
