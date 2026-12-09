package com.kintmin.presentation.ui.karaoke_pitch

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.presentation.ui.karaoke_pitch.view.stickyPitchRange
import com.kintmin.presentation.ui.karaoke_pitch.view.visiblePitchRange
import com.kintmin.presentation.ui.karaoke_pitch.view.rangeForRowHeight
import org.junit.Assert.assertEquals
import org.junit.Test

class PitchRollRangeTest {

    private val notes = listOf(PitchNote(1_000, 1_500, 64), PitchNote(2_000, 2_500, 67))

    // 보이는 음표 64·67 에 맞춘 범위
    private val fitted = visiblePitchRange(notes, 0f, 5_000f)

    @Test
    fun `보이는 음표가 지금 범위에 들면 음표를 더해도 범위를 그대로 둔다`() {
        val added = notes + PitchNote(3_000, 3_300, fitted.first.toInt())

        assertEquals(fitted, stickyPitchRange(fitted, added, 0f, 5_000f))
    }

    @Test
    fun `보이는 음표가 없으면 범위를 그대로 둔다`() {
        assertEquals(fitted, stickyPitchRange(fitted, notes, 10_000f, 15_000f))
    }

    @Test
    fun `음표가 범위를 벗어나면 다시 맞춘다`() {
        val outside = notes + PitchNote(3_000, 3_300, 40)

        assertEquals(visiblePitchRange(outside, 0f, 5_000f), stickyPitchRange(fitted, outside, 0f, 5_000f))
    }

    @Test
    fun `지금 범위가 지나치게 넓으면 다시 맞춘다`() {
        assertEquals(fitted, stickyPitchRange(33f to 86f, notes, 0f, 5_000f))
    }

    @Test
    fun `한 칸 높이에 맞춰 가운데를 두고 행 수를 늘린다`() {
        val widened = rangeForRowHeight(60f to 71f, heightPx = 600f, rowHeightPx = 20f)

        assertEquals(30f, widened.second - widened.first + 1)
        assertEquals(65.5f, (widened.first + widened.second) / 2)
    }

    @Test
    fun `그 높이로 음역이 다 들어가지 않으면 범위를 그대로 둔다`() {
        assertEquals(60f to 71f, rangeForRowHeight(60f to 71f, heightPx = 100f, rowHeightPx = 20f))
    }
}
