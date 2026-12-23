package com.kintmin.domain.melody_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TapTempoTest {

    private val tempo = TapTempo()

    @Test
    fun `두드린 간격이 빠르기가 된다`() {
        assertNull(tempo.tap(0))
        assertEquals(120, tempo.tap(500))
        assertEquals(120, tempo.tap(1_000))
    }

    @Test
    fun `쉬었다 두드리면 쉰 시간을 간격으로 치지 않는다`() {
        tempo.tap(0)
        tempo.tap(500)

        assertNull(tempo.tap(10_000))
        assertEquals(60, tempo.tap(11_000))
    }
}
