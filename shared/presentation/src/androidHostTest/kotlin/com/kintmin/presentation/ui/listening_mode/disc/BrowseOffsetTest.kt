package com.kintmin.presentation.ui.listening_mode.disc

import org.junit.Assert.assertEquals
import org.junit.Test

class BrowseOffsetTest {

    @Test
    fun `지금 곡이 목록에 없으면 고르지 않는다`() {
        assertEquals(0, browseOffset(steps = 2f, current = -1, lastIndex = -1))
        assertEquals(0, browseOffset(steps = 2f, current = -1, lastIndex = 3))
    }
}
