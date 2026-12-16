package com.kintmin.domain.audio_media.rule

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioMediaTextLimitTest {

    @Test
    fun `상한에 걸친 서로게이트 쌍은 쪼개지 않고 앞에서 자른다`() {
        val kept = "a".repeat(AudioMediaTextLimit.MAX_NAME_LENGTH - 1)

        assertEquals(kept, AudioMediaTextLimit.clampName(kept + "😀"))
    }
}
