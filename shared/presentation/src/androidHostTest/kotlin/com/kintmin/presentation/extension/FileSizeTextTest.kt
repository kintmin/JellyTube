package com.kintmin.presentation.extension

import org.junit.Assert.assertEquals
import org.junit.Test

class FileSizeTextTest {

    @Test
    fun `담기는 가장 큰 단위로 적는다`() {
        assertEquals("879.12KB", 879_120L.toFileSizeText())
        assertEquals("123.45MB", 123_450_000L.toFileSizeText())
        assertEquals("3.45GB", 3_450_000_000L.toFileSizeText())
    }

    @Test
    fun `딱 떨어지면 소수점을 떼고 끝의 0 도 떼어 낸다`() {
        assertEquals("0KB", 0L.toFileSizeText())
        assertEquals("1KB", 1_000L.toFileSizeText())
        assertEquals("89.5MB", 89_500_000L.toFileSizeText())
        assertEquals("2GB", 2_000_000_000L.toFileSizeText())
    }

    @Test
    fun `둘째 자리를 넘으면 반올림한다`() {
        assertEquals("1.24KB", 1_235L.toFileSizeText())
        assertEquals("1.23KB", 1_234L.toFileSizeText())
        assertEquals("12.35MB", 12_345_600L.toFileSizeText())
    }

    @Test
    fun `반올림이 단위를 넘기면 다음 단위로 올린다`() {
        assertEquals("999.99KB", 999_994L.toFileSizeText())
        assertEquals("1MB", 999_995L.toFileSizeText())
        assertEquals("1GB", 999_995_000L.toFileSizeText())
    }

    @Test
    fun `1KB 미만도 KB 로 적는다`() {
        assertEquals("0.88KB", 879L.toFileSizeText())
        assertEquals("0.5KB", 500L.toFileSizeText())
    }
}
