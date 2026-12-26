package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.melody_studio.model.MelodyNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BassLinesTest {

    /** 실제로 이을 수 있는 화음 가운데 여섯을 이은 것 몇 가지와, 화음마다 길이가 다른 것. */
    private val progressions = POSSIBLE_PROGRESSIONS.filter { it.links.size == 6 }.filterIndexed { index, _ -> index % 6 == 0 }
        .flatMap { listOf(it, it.uneven) }
    private val placements = listOf(null) + EMPTY_SONGS.map { it.atStart() }

    private fun ChordProgression.played(line: ChordBassLine?, pattern: ChordPattern, placement: ChordPlacement? = null): PlayedChords {
        val variation = ChordVariation(pattern = pattern, bassLine = line)
        return voicedProgressionOf(ChordSample.Varied(this, variation), placement).playedBy(variation)
    }

    /** 화음마다 그 화음이 울리는 동안 베이스가 짚는 음. 시작은 그 화음이 시작하는 때부터 잰다. */
    private fun PlayedChords.bassOfEach(): List<Pair<ChordSpan, List<MelodyNote>>> = spansOf(ChordRole.CHORDS).map { span ->
        span to phrase.bass.filter { it.startTick in span.ticks }.map { it.copy(startTick = it.startTick - span.ticks.first) }
    }

    private fun forEachSpan(line: ChordBassLine, check: (name: String, span: ChordSpan, bass: List<MelodyNote>) -> Unit) =
        placements.forEach { placement ->
            progressions.forEach { progression ->
                listOf(ChordPattern.BLOCK, ChordPattern.PULSE, ChordPattern.WALTZ, ChordPattern.FIVE_FOUR).forEach { pattern ->
                    progression.played(line, pattern, placement).bassOfEach().forEach { (span, bass) ->
                        check("$line $pattern ${placement?.score?.beatsPerBar}박 $progression ${bass.keys}", span, bass)
                    }
                }
            }
        }

    @Test
    fun `베이스를 바꿔도 위에서 치는 것과 화음이 바뀌는 때는 그대로고, 베이스가 없는 방식에는 생기지 않는다`() = placements.forEach { placement ->
        ChordPattern.entries.forEach { pattern ->
            val original = progressions.first().played(line = null, pattern, placement).phrase
            ChordBassLine.entries.forEach { line ->
                val phrase = progressions.first().played(line, pattern, placement).phrase

                // 우연에 맡기는 방식은 칠 때마다 다르다.
                val isRandom = pattern == ChordPattern.ALEATORIC || pattern == ChordPattern.STOCHASTIC
                if (!isRandom) assertEquals("$pattern", original.upper, phrase.upper)
                assertEquals("$pattern", original.cues to original.endTick, phrase.cues to phrase.endTick)
                if (pattern.hasBass) assertNotEquals("$pattern $line", original.bass, phrase.bass)
                assertEquals("$pattern $line", pattern.hasBass, phrase.bass.isNotEmpty())
            }
        }
    }

    @Test
    fun `어느 베이스든 화음이 바뀌면 그 화음의 베이스부터 짚고, 한 번에 한 음씩 다음 화음 앞에서 그친다`() = ChordBassLine.entries.forEach { line ->
        forEachSpan(line) { name, span, bass ->
            assertEquals(name, 0, bass.first().startTick)
            assertTrue(name, bass.first().midi.isSameNoteAs(span.chord.bass))
            bass.zipWithNext { note, next -> assertTrue(name, note.endTick <= next.startTick) }
            assertTrue(name, bass.last().endTick <= span.ticks.last + 1 - span.ticks.first)
        }
    }

    @Test
    fun `제 박자가 있는 방식에서는 베이스도 곡의 박자가 아니라 그 박자로 센다`() {
        val inOwnMeter = ChordPattern.entries.filter { it.beatsPerBar != null && it.hasBass }

        inOwnMeter.forEach { pattern ->
            ChordBassLine.entries.forEach { line ->
                val basses = placements.filterNotNull().associate { placement ->
                    placement.score.beatsPerBar to progressions.first().played(line, pattern, placement).phrase.bass
                }
                basses.forEach { (beats, bass) -> assertEquals("$pattern $line ${beats}박 곡", basses[pattern.beatsPerBar], bass) }
            }
        }
    }

    @Test
    fun `두 음을 번갈아 딛으면 두 박을 넘는 화음마다 근음과 5도가 다 들린다`() = forEachSpan(ChordBassLine.ROOT_AND_FIFTH) { name, span, bass ->
        val tones = bass.keys.map { (it - span.chord.bass).mod(12) }

        assertEquals(name, List(tones.size) { if (it % 2 == 0) 0 else (span.chord.lowFifth - span.chord.lowBass) }, tones)
        if (span.ticks.count() >= 2 * BEAT) assertTrue(name, tones.size > 1)
    }

    @Test
    fun `넓게 펼쳐 오르면 장화음에서 1도, 5도, 8도, 10도를 차례로 짚는다`() {
        val bass = voiced(C_MAJOR, F_MINOR).let { it.withBass(it.block(), ChordBassLine.TENTHS, beatsPerBar = 4) }.bass

        assertEquals(listOf(36, 43, 48, 52, 41, 48, 53, 56), bass.keys)
    }

    @Test
    fun `걸어가는 베이스는 박마다 다른 음을 짚으며 다음 화음의 베이스에 온음 안으로 다가간다`() = placements.forEach { placement ->
        progressions.forEach { progression ->
            val chords = progression.played(ChordBassLine.WALKING, ChordPattern.PULSE, placement).bassOfEach()
            val name = "${placement?.score?.beatsPerBar}박 " + chords.map { (span, bass) -> span.ticks.count() / BEAT to bass.keys }

            chords.zipWithNext { (_, bass), (_, next) ->
                if (bass.size > 1) assertTrue(name, abs(next.first().midi - bass.last().midi) in 1..2)
            }
            chords.forEach { (span, bass) ->
                assertTrue(name, bass.keys.zipWithNext().none { (key, next) -> key == next })
                assertTrue(name, bass.zipWithNext().all { (note, next) -> next.startTick - note.startTick in BEAT..BEAT + EIGHTH })
                assertTrue(name, span.ticks.count() - bass.last().startTick <= BEAT + EIGHTH)
            }
        }
    }
}
