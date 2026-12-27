package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.melody_studio.model.MelodyNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DancePatternsTest {

    private val voices = voiced(C_MAJOR)

    private fun List<MelodyNote>.bars(length: Int = 3 * BEAT): List<List<MelodyNote>> = listOf(part(0, length), part(1, length))
    private val List<MelodyNote>.loudestBeats: List<Int> get() = filter { note -> note.velocity == maxOf { it.velocity } }.starts

    @Test
    fun `왈츠는 첫 박을 베이스로 딛고 뒤의 두 박에 화음을 친다`() {
        val waltz = voices.waltz()

        waltz.notes.bars().forEach { bar -> assertEquals(listOf(0), bar.loudestBeats) }
        waltz.bass.bars().forEach { bar -> assertEquals(listOf(0), bar.starts) }
        waltz.upper.bars().forEach { bar -> assertEquals(listOf(BEAT, 2 * BEAT), bar.starts) }
    }

    @Test
    fun `마주르카는 첫 박이 아니라 둘째나 셋째 박이 세다`() {
        val accents = voices.mazurka().notes.bars().map { it.loudestBeats.single() }

        assertTrue("$accents", accents.all { it == BEAT || it == 2 * BEAT })
    }

    @Test
    fun `폴로네즈는 8분음표 하나와 16분음표 둘로 시작한다`() = voices.polonaise().upper.bars().forEach { bar ->
        assertEquals(listOf(0, EIGHTH, EIGHTH + SIXTEENTH, BEAT), bar.starts.take(4))
        assertEquals(listOf(0), bar.loudestBeats)
    }

    @Test
    fun `미뉴에트는 세 박을 빠짐없이 고르게 딛는다`() = voices.minuet().upper.bars().forEach { bar ->
        assertTrue(bar.starts.containsAll(listOf(0, BEAT, 2 * BEAT)))
    }

    @Test
    fun `하바네라의 베이스는 붙점 리듬 뒤에 고른 두 음이 온다`() = voices.habanera().bass.bars(length = 2 * BEAT).forEach { bar ->
        assertEquals(listOf(0, BEAT * 3 / 4, BEAT, BEAT * 3 / 2), bar.starts)
    }
}
