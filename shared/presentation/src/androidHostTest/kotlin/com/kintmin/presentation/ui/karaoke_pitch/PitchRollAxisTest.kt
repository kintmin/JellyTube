package com.kintmin.presentation.ui.karaoke_pitch

import com.kintmin.presentation.ui.karaoke_pitch.view.PitchRollAxis
import org.junit.Assert.assertEquals
import org.junit.Test

class PitchRollAxisTest {

    // 60~71 열두 행, 행 높이 10px
    private val axis = PitchRollAxis(low = 60f, high = 71f, heightPx = 120f)

    @Test
    fun `행 안 어디를 눌러도 그 행의 음이다`() {
        assertEquals(71, axis.midiAt(0f))
        assertEquals(71, axis.midiAt(9.9f))
        assertEquals(70, axis.midiAt(10.1f))
        assertEquals(60, axis.midiAt(119f))
    }

    @Test
    fun `음의 행 위쪽 끝을 다시 읽으면 같은 음이다`() {
        (60..71).forEach { midi -> assertEquals(midi, axis.midiAt(axis.yOf(midi) + 1f)) }
    }

    @Test
    fun `범위를 옮기는 중이면 반쯤 잘린 행은 고를 수 있는 행에서 뺀다`() {
        assertEquals(61..71, PitchRollAxis(low = 60.5f, high = 71.5f, heightPx = 120f).visibleMidiRange)
    }
}
