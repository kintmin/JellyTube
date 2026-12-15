package com.kintmin.presentation.ui.listening_mode.playback_bar

import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackTimeTextTest {

    @Test
    fun `한 시간이 안 돼도 시를 두 자리로 적는다`() {
        assertEquals("00:00:00", playbackTimeText(0.seconds))
        assertEquals("00:00:59", playbackTimeText(59.seconds))
        assertEquals("00:01:03", playbackTimeText(63.seconds))
    }
}
