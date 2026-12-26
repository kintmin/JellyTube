package com.kintmin.presentation.extension

import org.junit.Assert.assertEquals
import org.junit.Test

class SeaCreatureTextTest {

    @Test
    fun `길이는 크기에 맞는 단위로 적고 1mm 의 차이도 잃지 않는다`() {
        val expected = mapOf(
            5 to "5mm",
            10 to "1cm",
            73 to "7.3cm",
            250 to "25cm",
            999 to "99.9cm",
            1_000 to "1m",
            1_001 to "1.001m",
            12_050 to "12.05m",
            30_000 to "30m",
        )

        assertEquals(expected, expected.mapValues { (millimeters, _) -> lengthText(millimeters) })
    }
}
