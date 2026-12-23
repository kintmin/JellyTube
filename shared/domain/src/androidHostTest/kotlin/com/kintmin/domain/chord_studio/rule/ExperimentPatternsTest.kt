package com.kintmin.domain.chord_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

class ExperimentPatternsTest {

    @Test
    fun `오스티나토는 저음만 바뀌고 위의 모양은 그대로다`() {
        val phrase = voiced(C_MAJOR, F_MINOR).ostinato()
        val (first, second) = (0..1).map { index -> phrase.part(index, 4 * BEAT).sortedBy { it.midi } }

        assertTrue(first.first().midi % 12 != second.first().midi % 12)
        assertEquals(first.drop(1).toSet(), second.drop(1).toSet())
    }

    @Test
    fun `12음 줄은 열두 음을 한 번씩 쓰고 그대로 되짚어 온다`() = POSSIBLE_VOICES.forEach { voices ->
        val keys = voices.twelveToneRow().notes.sortedBy { it.startTick }.keys
        val row = keys.take(12)

        assertEquals("${voices.chords.map { it.keys }}", 12, row.map { it % 12 }.toSet().size)
        assertEquals(row.reversed(), keys.drop(12))
    }

    @Test
    fun `총렬주의는 높이와 길이를 같은 줄이 정한다`() = POSSIBLE_VOICES.forEach { voices ->
        val notes = voices.totalSerialism().notes
        val first = notes.first()

        assertEquals(12, notes.map { it.midi % 12 }.toSet().size)
        notes.forEach { note ->
            assertEquals("${voices.chords.map { it.keys }}", (note.midi - first.midi).mod(12) + 1, note.lengthTick / first.lengthTick)
        }
    }

    @Test
    fun `배음은 저음의 진동수를 정수배한 음이다`() {
        val keys = voiced(C_MAJOR).harmonicSeries().notes.keys.sorted()

        keys.forEachIndexed { index, key ->
            val ratio = 2.0.pow((key - keys.first()) / 12.0)
            assertTrue("$index $ratio", abs(ratio / (index + 1) - 1) < 0.03)
        }
    }

    @Test
    fun `틴티나불리는 가락이 한 걸음씩 걷고 종은 그 바로 아래 화음음만 울린다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.tintinnabuli()
        val melody = phrase.notes.filter { it.velocity == ACCENT }
        val bells = phrase.notes.filter { it.velocity == NORMAL }

        melody.zipWithNext { before, after -> assertTrue("${voices.chords.map { it.keys }}", abs(after.midi - before.midi) in 1..2) }
        melody.zip(bells).forEachIndexed { index, (note, bell) ->
            val chord = voices.chords[index / 4]
            assertEquals(bell.midi, (LOWEST_KEY until note.midi).last { it % 12 in chord.pitchClasses })
        }
    }

    @Test
    fun `규칙이 짓는 무늬도 화음의 음만 쓴다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.cellularAutomaton()
        voices.chords.forEachIndexed { index, chord ->
            assertTrue("${chord.keys}", phrase.part(index, 4 * BEAT).keys.all { it % 12 in chord.pitchClasses })
        }
    }
}
