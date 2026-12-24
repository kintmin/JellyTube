package com.kintmin.domain.chord_studio.rule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPatternsTest {

    private val chordLength = 4 * BEAT

    private fun forEachChord(
        play: VoicedProgression.() -> Phrase,
        check: (name: String, chord: ChordVoices, phrase: Phrase, index: Int) -> Unit,
    ) = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.play()
        voices.chords.forEachIndexed { index, chord -> check("${voices.name} $index", chord, phrase, index) }
    }

    @Test
    fun `위로 펼치면 오르기만 하고 아래로 펼치면 내리기만 한다`() {
        forEachChord({ upward() }) { name, _, phrase, index ->
            val keys = phrase.upper.part(index * 2, chordLength / 2).keys
            assertEquals(name, keys.distinct().sorted(), keys)
        }
        forEachChord({ downward() }) { name, _, phrase, index ->
            val keys = phrase.upper.part(index * 2, chordLength / 2).keys
            assertEquals(name, keys.distinct().sortedDescending(), keys)
        }
    }

    @Test
    fun `알베르티 베이스는 낮은 음, 높은 음, 가운데 음, 높은 음 순서다`() = forEachChord({ albertiBass() }) { name, _, phrase, index ->
        val left = phrase.upper.part(index, chordLength).filter { it.lengthTick < BEAT }.keys
        val (low, high, middle) = left

        assertTrue(name, low < middle && middle < high)
        assertEquals(name, listOf(low, high, middle, high, low, high, middle, high), left)
    }

    @Test
    fun `페달 포인트는 화음이 바뀌어도 첫 화음의 베이스를 붙잡고 화음의 음은 위에서 모두 울린다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.pedalPoint()

        voices.chords.forEachIndexed { index, chord ->
            val pedal = phrase.bass.part(index, chordLength).single()
            val upper = phrase.upper.part(index, chordLength).keys
            assertTrue(voices.name, pedal.midi.isSameNoteAs(voices.chords.first().bass))
            assertTrue(voices.name, upper.all { it >= pedal.midi })
            assertEquals(voices.name, chord.pitchClasses, upper.map { it % 12 }.toSet())
        }
    }

    @Test
    fun `돌림노래의 뒤 성부는 앞 성부를 늦게 그대로 따라간다`() = POSSIBLE_VOICES.forEach { voices ->
        val phrase = voices.canon()
        val (leader, follower) = phrase.upper.partition { it.velocity == ACCENT }
        val delay = follower.starts.first() - leader.starts.first()

        assertTrue(delay > 0)
        assertEquals(
            leader.map { Triple(it.startTick + delay, it.lengthTick, it.midi % 12) }.sortedBy { it.first },
            follower.map { Triple(it.startTick, it.lengthTick, it.midi % 12) }.sortedBy { it.first },
        )
    }

    @Test
    fun `반대로 벌어지기는 위가 오르면 아래가 내린다`() = forEachChord({ contraryMotion() }) { name, _, phrase, index ->
        val pairs = phrase.notes.part(index, chordLength).groupBy { it.startTick }.toSortedMap().values.map { it.keys }

        pairs.zipWithNext { before, after ->
            assertTrue(name, (after.max() - before.max()) * (after.min() - before.min()) <= 0)
        }
    }

    @Test
    fun `자리바꿈은 맨 아래 음이 한 옥타브 위로 올라간다`() = forEachChord({ inversions() }) { name, _, phrase, index ->
        val chords = (0..3).map { phrase.upper.part(index * 4 + it, BEAT).keys.sorted() }

        chords.zipWithNext { before, after -> assertEquals(name, (before.drop(1) + (before.first() + 12)).sorted(), after) }
    }
}
