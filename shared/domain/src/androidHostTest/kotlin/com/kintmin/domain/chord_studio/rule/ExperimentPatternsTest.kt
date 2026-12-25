package com.kintmin.domain.chord_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

class ExperimentPatternsTest {

    @Test
    fun `오스티나토는 베이스만 바뀌고 위의 모양은 그대로다`() {
        val phrase = voiced(C_MAJOR, F_MINOR).ostinato()

        assertEquals(listOf(C_MAJOR.first(), F_MINOR.first()), phrase.bass.keys)
        assertEquals(phrase.upper.part(0, 4 * BEAT), phrase.upper.part(1, 4 * BEAT))
    }

    @Test
    fun `12음 줄은 열두 음을 한 번씩 쓰고 그대로 되짚어 온다`() = POSSIBLE_VOICES.forEach { voices ->
        val keys = voices.twelveToneRow().notes.sortedBy { it.startTick }.keys
        val row = keys.take(12)

        assertEquals(voices.name, 12, row.map { it % 12 }.toSet().size)
        assertEquals(row.reversed(), keys.drop(12))
    }

    @Test
    fun `총렬주의는 높이와 길이를 같은 줄이 정한다`() = POSSIBLE_VOICES.forEach { voices ->
        val notes = voices.totalSerialism().notes
        val first = notes.first()

        assertEquals(12, notes.map { it.midi % 12 }.toSet().size)
        notes.forEach { note ->
            assertEquals(voices.name, (note.midi - first.midi).mod(12) + 1, note.lengthTick / first.lengthTick)
        }
    }

    @Test
    fun `배음은 베이스의 진동수를 정수배한 음이다`() {
        val pitches = voiced(C_MAJOR).harmonicSeries().notes.map { it.pitch }.sorted()

        pitches.forEachIndexed { index, pitch -> assertEquals(index + 1.0, 2.0.pow((pitch - pitches.first()) / 12), 0.01) }
    }

    @Test
    fun `사분음은 맨 윗소리만 반음의 절반씩 오르내리고, 나머지는 화음의 음을 길게 깐다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.quarterTones()
        voices.chords.forEachIndexed { index, chord ->
            val (line, held) = phrase.upper.part(index, 4 * BEAT).sortedBy { it.startTick }.partition { it.lengthTick < EIGHTH }

            assertEquals(voices.name, chord.top.toDouble(), line.minOf { it.pitch }, 0.0)
            line.zipWithNext { one, next -> assertEquals(voices.name, 0.5, abs(next.pitch - one.pitch), 0.0) }
            assertTrue(voices.name, held.all { it.midi in chord.upper && it.cents == 0 })
        }
    }

    @Test
    fun `틴티나불리는 가락이 한 걸음씩 걷고 종은 그 바로 아래 화음음만 울린다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.tintinnabuli()
        val melody = phrase.upper.filter { it.velocity == ACCENT }
        val bells = phrase.upper.filter { it.velocity == NORMAL }

        melody.zipWithNext { before, after -> assertTrue(voices.name, abs(after.midi - before.midi) in 1..2) }
        melody.zip(bells).forEachIndexed { index, (note, bell) ->
            val chord = voices.chords[index / 4]
            assertEquals(bell.midi, (LOWEST_KEY until note.midi).last { it % 12 in chord.pitchClasses })
        }
    }

    @Test
    fun `규칙이 짓는 무늬도 화음의 음만 쓴다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.cellularAutomaton()
        voices.chords.forEachIndexed { index, chord ->
            assertTrue(voices.name, phrase.notes.part(index, 4 * BEAT).keys.all { it in chord })
        }
    }
}
