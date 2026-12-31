package com.kintmin.presentation.extension

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class AudioSubTitleTextTest {

    @Test
    fun `빈 항목은 구분자를 남기지 않는다`() {
        assertEquals("3:00", audioSubTitleText(artist = "", audioDuration = 3.minutes, description = " "))
        assertEquals("test | 3:00", audioSubTitleText(artist = "test", audioDuration = 3.minutes, description = ""))
        assertEquals("3:00 | 설명", audioSubTitleText(artist = "", audioDuration = 3.minutes, description = "설명"))
    }
}
