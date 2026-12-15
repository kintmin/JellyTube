package com.kintmin.presentation.extension

import org.junit.Assert.assertEquals
import org.junit.Test

class FileSizeTextTest {

    @Test
    fun `딱 떨어지면 소수점을 떼고 끝의 0 도 떼어 낸다`() {
        assertEquals("0KB", 0L.toFileSizeText())
        assertEquals("1KB", 1_000L.toFileSizeText())
        assertEquals("89.5MB", 89_500_000L.toFileSizeText())
        assertEquals("2GB", 2_000_000_000L.toFileSizeText())
    }

    @Test
    fun `반올림이 단위를 넘기면 다음 단위로 올린다`() {
        assertEquals("999.99KB", 999_994L.toFileSizeText())
        assertEquals("1MB", 999_995L.toFileSizeText())
        assertEquals("1GB", 999_995_000L.toFileSizeText())
    }
}
