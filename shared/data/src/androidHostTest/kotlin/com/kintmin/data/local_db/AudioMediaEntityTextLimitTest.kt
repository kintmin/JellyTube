package com.kintmin.data.local_db

import com.kintmin.data.local_db.model.AudioMediaEntity
import com.kintmin.data.local_db.model.clampText
import com.kintmin.domain.audio_media.AudioMediaTextLimit
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioMediaEntityTextLimitTest {

    @Test
    fun `제목과 아티스트와 설명을 각자의 도메인 상한으로 자른다`() {
        val over = AudioMediaTextLimit.MAX_NAME_LENGTH + AudioMediaTextLimit.MAX_ARTIST_LENGTH + AudioMediaTextLimit.MAX_DESCRIPTION_LENGTH
        val entity = AudioMediaEntity(
            source = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            name = "a".repeat(over),
            artist = "b".repeat(over),
            description = "c".repeat(over),
            audioFileNameWithExt = "a.m4a",
        )

        val clamped = entity.clampText()

        assertEquals(AudioMediaTextLimit.MAX_NAME_LENGTH, clamped.name.length)
        assertEquals(AudioMediaTextLimit.MAX_ARTIST_LENGTH, clamped.artist.length)
        assertEquals(AudioMediaTextLimit.MAX_DESCRIPTION_LENGTH, clamped.description.length)
    }
}
