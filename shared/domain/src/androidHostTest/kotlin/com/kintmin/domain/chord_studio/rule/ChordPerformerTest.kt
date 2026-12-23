package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.rule.ChipSynth
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordPerformerTest {

    private val changes = Scale.entries.map(::ScaleChange) + ChordSubstitution.entries
    private val plainSamples: List<ChordSample> = ChordKind.entries.map { ChordSample.Single(it) } +
        ChordConnection.entries.map { ChordSample.Connected(it) } +
        POSSIBLE_PROGRESSIONS.map { ChordSample.Linked(it) }

    /** 화음 바꾸기와 치는 방식을 모두 짝지으면 너무 많아, 바꾸기만 한 것과 몇 가지 화음에서 짝지은 것을 본다. */
    private val variedSamples: List<ChordSample> =
        POSSIBLE_PROGRESSIONS.flatMap { progression -> changes.map { ChordSample.Varied(progression, ChordVariation(change = it)) } } +
            POSSIBLE_PROGRESSIONS.filterIndexed { index, _ -> index % 13 == 1 }.flatMap { progression ->
                changes.flatMap { change ->
                    ChordPattern.entries.map { ChordSample.Varied(progression, ChordVariation(change, it, ChordTempo.FAST)) }
                }
            }

    private val ChordPerformance.notes: List<MelodyNote> get() = (score.layers.single() as MelodyNoteLayer).notes

    /** 곡 없이 칠 때와 3박 곡에서 칠 때. 4박 곡에서는 그대로 치는 화음의 길이만 곡 없이 칠 때와 다르다. */
    private val songs = listOf(null, MelodyScore(beatsPerBar = 3))

    private fun forEachPerformance(
        samples: List<ChordSample>,
        patterns: List<ChordPattern>,
        check: (name: String, sample: ChordSample, performance: ChordPerformance) -> Unit,
    ) = songs.forEach { song ->
        samples.forEach { sample ->
            patterns.forEach { check("$song $sample $it", sample, performChords(sample, it, MelodyInstrument.LEAD, song = song)) }
        }
    }

    private fun forEachPossiblePerformance(check: (name: String, performance: ChordPerformance) -> Unit) {
        forEachPerformance(plainSamples, ChordPattern.entries) { name, _, performance -> check(name, performance) }
        forEachPerformance(variedSamples, listOf(ChordPattern.BLOCK)) { name, _, performance -> check(name, performance) }
    }

    @Test
    fun `어떻게 쳐도 여음까지 합쳐 신스가 한꺼번에 낼 수 있는 소리 수를 넘지 않는다`() {
        val longestReleaseMs = MelodyInstrument.entries.maxOf { it.patch.releaseMs }.toLong()
        forEachPossiblePerformance { name, performance ->
            val release = performance.score.tickAt(longestReleaseMs)
            val changesInCount = performance.notes.flatMap { listOf(it.startTick to 1, it.endTick + release to -1) }
                .sortedWith(compareBy({ it.first }, { it.second }))
            val mostAtOnce = changesInCount.runningFold(0) { count, (_, change) -> count + change }.max()

            assertTrue("$name: $mostAtOnce", mostAtOnce <= ChipSynth.VOICE_COUNT)
        }
    }

    @Test
    fun `어떻게 쳐도 모든 음이 건반 안에서 소리를 낸다`() = forEachPossiblePerformance { name, performance ->
        performance.notes.forEach { note ->
            assertTrue("$name $note", note.midi in LOWEST_KEY..HIGHEST_KEY && note.lengthTick > 0 && note.velocity in 1..127)
        }
    }

    @Test
    fun `화음 하나를 들어 볼 때 쓰는 방식은 화음의 음을 빠뜨리지도 더하지도 않는다`() =
        forEachPerformance(plainSamples, ChordPattern.FAITHFUL) { name, sample, performance ->
            val heard = performance.notes.groupBy({ performance.chordIndexAt(performance.score.msOf(it.startTick)) }, { it.midi % 12 })

            sample.chords.forEachIndexed { index, chord ->
                assertEquals(name, chord.map { it.midi % 12 }.toSet(), heard[index]?.toSet())
            }
        }

    @Test
    fun `음을 줄 세우는 방식이 아니면 이은 화음을 빠짐없이 짚는다`() {
        val patterns = ChordPattern.entries - listOf(ChordPattern.TWELVE_TONE_ROW, ChordPattern.TOTAL_SERIALISM)
        forEachPerformance(plainSamples, patterns) { name, sample, performance ->
            assertEquals(name, sample.chords.indices.toSet(), performance.cues.map { it.chordIndex }.toSet())
        }
    }

    @Test
    fun `울리는 화음은 시간 순서로 짚는다`() = forEachPossiblePerformance { name, performance ->
        assertEquals(name, performance.cues.sortedBy { it.startTick }, performance.cues)
    }

    @Test
    fun `제 박자가 있는 방식은 그 박자의 악보가 되고, 나머지는 곡의 박자를 따른다`() = EMPTY_SONGS.forEach { song ->
        ChordPattern.entries.forEach { pattern ->
            val performance = performChords(ChordSample.Single(ChordKind.MAJOR), pattern, MelodyInstrument.LEAD, song = song)

            assertEquals("$pattern", pattern.beatsPerBar ?: song.beatsPerBar, performance.score.beatsPerBar)
        }
    }

    @Test
    fun `우연에 맡기는 방식은 칠 때마다 다르다`() {
        val sample = ChordSample.Linked(POSSIBLE_PROGRESSIONS[1])
        listOf(ChordPattern.ALEATORIC, ChordPattern.STOCHASTIC).forEach { pattern ->
            assertEquals("$pattern", 5, List(5) { performChords(sample, pattern, MelodyInstrument.LEAD) }.distinct().size)
        }
    }

    @Test
    fun `서로 똑같이 들리는 방식이 없다`() = songs.forEach { song ->
        val sample = ChordSample.Linked(POSSIBLE_PROGRESSIONS[1])
        val patternsByNotes = ChordPattern.entries.groupBy {
            performChords(sample, it, MelodyInstrument.LEAD, song = song).notes.toSet()
        }

        assertTrue("$song ${patternsByNotes.values.filter { it.size > 1 }}", patternsByNotes.size == ChordPattern.entries.size)
    }
}
