package com.kintmin.presentation.ui.common

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RelativeDateLabelTest {

    private val today = LocalDate(2026, 12, 8)

    @Test
    fun `가까운 날은 오늘·어제·며칠 전으로 쓴다`() {
        assertEquals("오늘", relativeDateLabel(today, today))
        assertEquals("어제", relativeDateLabel(LocalDate(2026, 12, 7), today))
        assertEquals("6일 전", relativeDateLabel(LocalDate(2026, 12, 2), today))
    }

    @Test
    fun `일주일부터 4주 전까지는 주로 쓴다`() {
        assertEquals("1주 전", relativeDateLabel(LocalDate(2026, 12, 1), today))
        assertEquals("3주 전", relativeDateLabel(LocalDate(2026, 11, 11), today))
    }

    @Test
    fun `그보다 오래되면 날짜로 쓰고 해가 다르면 연도를 붙인다`() {
        assertEquals("11월 10일", relativeDateLabel(LocalDate(2026, 11, 10), today))
        assertEquals("2025년 12월 25일", relativeDateLabel(LocalDate(2025, 12, 25), today))
    }
}
