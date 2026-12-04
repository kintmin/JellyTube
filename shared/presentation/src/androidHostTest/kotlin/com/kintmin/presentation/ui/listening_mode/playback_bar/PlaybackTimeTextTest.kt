package com.kintmin.presentation.ui.listening_mode.playback_bar

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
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

    @Test
    fun `한 시간을 넘기면 시가 오른다`() {
        assertEquals("01:02:03", playbackTimeText(1.hours + 123.seconds))
        assertEquals("12:00:00", playbackTimeText(12.hours))
    }

    @Test
    fun `초 아래는 버리고 음수는 0 이다`() {
        assertEquals("00:00:01", playbackTimeText(1_999.milliseconds))
        assertEquals("00:00:00", playbackTimeText((-5).seconds))
    }
}
