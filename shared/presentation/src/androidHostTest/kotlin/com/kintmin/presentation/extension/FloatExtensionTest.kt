package com.kintmin.presentation.extension

import com.kintmin.presentation.extension.toFixed
import org.junit.Assert.assertEquals
import org.junit.Test

class FloatExtensionTest {

    @Test
    fun `toFixed 는 자리수를 채워 표기한다`() {
        assertEquals("1.0", 1.0f.toFixed(1))
        assertEquals("1.00", 1.0f.toFixed(2))
        assertEquals("0.50", 0.5f.toFixed(2))
        assertEquals("3.00", 3.0f.toFixed(2))
    }

    @Test
    fun `toFixed 는 반올림한다`() {
        assertEquals("1.3", 1.25f.toFixed(1))
        assertEquals("1.25", 1.25f.toFixed(2))
        assertEquals("1", 1.4f.toFixed(0))
        assertEquals("2", 1.5f.toFixed(0))
    }
}
