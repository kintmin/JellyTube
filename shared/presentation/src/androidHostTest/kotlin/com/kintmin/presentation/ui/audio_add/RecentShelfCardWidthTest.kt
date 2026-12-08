package com.kintmin.presentation.ui.audio_add

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentShelfCardWidthTest {

    @Test
    fun `폰 폭에서는 마지막 카드가 4분의 1 잘린다`() {
        val maxWidth = 390.dp
        val cardWidth = recentShelfCardWidth(maxWidth)

        val visibleCards = (maxWidth - RECENT_SHELF_START_PADDING - RECENT_SHELF_GAP * 2) / cardWidth
        assertEquals(2.75f, visibleCards, 0.001f)
    }

    @Test
    fun `넓은 화면에서는 카드가 상한보다 커지지 않는다`() {
        assertEquals(160.dp, recentShelfCardWidth(1200.dp))
    }
}
