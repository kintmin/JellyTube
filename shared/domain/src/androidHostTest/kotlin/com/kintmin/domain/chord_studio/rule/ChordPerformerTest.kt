package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.rule.ChipSynth
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChordPerformerTest {

    private val changes = Scale.entries.map(::ScaleChange) + ChordSubstitution.entries
    private val shapes: List<ChordSample.Plain> =
        ChordKind.entries.map { ChordSample.Single(it) } + ChordConnection.entries.map { ChordSample.Connected(it) }
    private val linked: List<ChordSample.Plain> = POSSIBLE_PROGRESSIONS.map { ChordSample.Linked(it) }

    /** 화음 바꾸기와 보이싱, 치는 방식을 모두 짝지으면 너무 많아, 하나만 고른 것과 몇 가지 화음에서 둘씩 짝지은 것을 본다. */
    private val variedSamples: List<ChordSample> = POSSIBLE_PROGRESSIONS.flatMap { progression ->
        (changes + ChordVoicing.entries).map { ChordSample.Varied(progression, ChordVariation() + it) }
    } + POSSIBLE_PROGRESSIONS.filterIndexed { index, _ -> index % 13 == 1 }.flatMap { progression ->
        val fast = ChordVariation(tempo = ChordTempo.FAST)
        (changes + ChordVoicing.entries).flatMap { technique ->
            (ChordPattern.entries + ChordVoicing.entries).map { ChordSample.Varied(progression, fast + it + technique) }
        }
    }

    private val ChordPerformance.layers: List<MelodyNoteLayer> get() = score.layers.filterIsInstance<MelodyNoteLayer>()
    private val ChordPerformance.notes: List<MelodyNote> get() = layers.flatMap { it.notes }

    private val ChordSample.pitchClasses: List<Set<Int>>
        get() = when (this) {
            is ChordSample.Single -> listOf(chord.pitchClasses)
            is ChordSample.Connected -> connection.example.map { chord -> chord.map { it.midi % 12 }.toSet() }
            is ChordSample.Linked -> progression.chords.map { it.pitchClasses }
            is ChordSample.Varied -> progression.chords.map { it.pitchClasses }
        }

    /** 곡 없이 칠 때와 3박 곡의 멜로디 아래에서 칠 때. 4박 곡에서는 그대로 치는 화음의 길이만 곡 없이 칠 때와 다르다. */
    private val placements = listOf(null, songAbove(67, beatsPerBar = 3).atStart())

    private fun forEachPerformance(
        samples: List<ChordSample>,
        patterns: List<ChordPattern>,
        check: (name: String, sample: ChordSample, performance: ChordPerformance) -> Unit,
    ) = placements.forEach { placement ->
        samples.forEach { sample ->
            patterns.forEach {
                val name = "${placement?.score?.beatsPerBar}박 곡 $sample $it"
                check(name, sample, performChords(sample, it, MelodyInstrument.LEAD, placement = placement))
            }
        }
    }

    /** 화음 하나와 잇는 방법의 예는 화음의 음을 그대로 울리는 방식으로만 들어 본다. */
    private fun forEachPossiblePerformance(check: (name: String, performance: ChordPerformance) -> Unit) {
        forEachPerformance(shapes, ChordPattern.FAITHFUL) { name, _, performance -> check(name, performance) }
        forEachPerformance(linked, ChordPattern.entries) { name, _, performance -> check(name, performance) }
        forEachPerformance(variedSamples, listOf(ChordPattern.BLOCK)) { name, _, performance -> check(name, performance) }
    }

    @Test
    fun `어떻게 쳐도 여음까지 합쳐 신스가 한 레이어에서 한꺼번에 낼 수 있는 소리 수를 넘지 않는다`() {
        val longestReleaseMs = MelodyInstrument.entries.maxOf { it.patch.releaseMs }.toLong()
        forEachPossiblePerformance { name, performance ->
            val release = performance.score.tickAt(longestReleaseMs)
            performance.layers.forEach { layer ->
                val changesInCount = layer.notes.flatMap { listOf(it.startTick to 1, it.endTick + release to -1) }
                    .sortedWith(compareBy({ it.first }, { it.second }))
                val mostAtOnce = changesInCount.runningFold(0) { count, (_, change) -> count + change }.max()

                assertTrue("$name ${layer.instrument}: $mostAtOnce", mostAtOnce <= ChipSynth.VOICE_COUNT)
            }
        }
    }

    @Test
    fun `어떻게 쳐도 모든 음이 건반 안에서 소리를 낸다`() = forEachPossiblePerformance { name, performance ->
        performance.notes.forEach { note ->
            assertTrue("$name $note", note.midi in LOWEST_KEY..HIGHEST_KEY && note.lengthTick > 0 && note.velocity in 1..127)
        }
    }

    @Test
    fun `이은 화음은 고른 악기와 베이스가 나눠 치고, 화음 하나의 모양을 들어 볼 때는 고른 악기만 친다`() {
        POSSIBLE_PROGRESSIONS.forEach { progression ->
            val layers = performChords(ChordSample.Linked(progression), ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD).layers

            assertEquals("$progression", listOf(MelodyInstrument.SOFT_LEAD, MelodyInstrument.BASS), layers.map { it.instrument })
            assertEquals("$progression", progression.chords.map { it.root.pitchClass }, layers[1].notes.map { it.midi % 12 })
        }
        shapes.forEach { sample ->
            val layers = performChords(sample, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD).layers

            assertEquals("$sample", listOf(MelodyInstrument.SOFT_LEAD), layers.map { it.instrument })
        }
    }

    @Test
    fun `화음 하나를 들어 볼 때 쓰는 방식은 화음의 음을 빠뜨리지도 더하지도 않는다`() =
        forEachPerformance(shapes + linked, ChordPattern.FAITHFUL) { name, sample, performance ->
            val heard = performance.notes.groupBy({ performance.chordIndexAt(performance.score.msOf(it.startTick)) }, { it.midi % 12 })

            sample.pitchClasses.forEachIndexed { index, chord -> assertEquals(name, chord, heard[index]?.toSet()) }
        }

    @Test
    fun `음을 줄 세우는 방식이 아니면 이은 화음을 빠짐없이 짚는다`() {
        val patterns = ChordPattern.entries - listOf(ChordPattern.TWELVE_TONE_ROW, ChordPattern.TOTAL_SERIALISM)
        forEachPerformance(linked, patterns) { name, sample, performance ->
            assertEquals(name, sample.pitchClasses.indices.toSet(), performance.cues.map { it.chordIndex }.toSet())
        }
    }

    @Test
    fun `울리는 화음은 시간 순서로 짚는다`() = forEachPossiblePerformance { name, performance ->
        assertEquals(name, performance.cues.sortedBy { it.startTick }, performance.cues)
    }

    @Test
    fun `제 박자가 있는 방식은 그 박자의 악보가 되고, 나머지는 곡의 박자를 따른다`() = EMPTY_SONGS.forEach { song ->
        ChordPattern.entries.forEach { pattern ->
            val performance =
                performChords(ChordSample.Single(ChordKind.MAJOR), pattern, MelodyInstrument.LEAD, placement = song.atStart())

            assertEquals("$pattern", pattern.beatsPerBar ?: song.beatsPerBar, performance.score.beatsPerBar)
        }
    }

    @Test
    fun `세기를 바꿔도 멜로디까지 치는 음과 때는 그대로고, 여리게 치면 모든 음이 여려진다`() {
        val sample = SongTheme.entries.first().let { it.songOver(it.flows.first().progression, placement = null) }
        ChordPattern.entries.forEach { pattern ->
            val (soft, normal, loud) = listOf(ChordDynamics.SOFT, ChordDynamics.NORMAL, ChordDynamics.LOUD).map { dynamics ->
                val varied = sample.copy(variation = ChordVariation(pattern = pattern, dynamics = dynamics))
                performChords(varied, ChordPattern.BLOCK, MelodyInstrument.LEAD, Random(seed = 1)).notes
            }

            listOf(soft, loud).forEach { changed ->
                assertEquals("$pattern", normal.map { it.copy(velocity = 0) }, changed.map { it.copy(velocity = 0) })
            }
            soft.zip(normal).forEach { (soft, normal) -> assertTrue("$pattern $normal", soft.velocity in 1 until normal.velocity) }
            loud.zip(normal).forEach { (loud, normal) -> assertTrue("$pattern $normal", loud.velocity in normal.velocity..127) }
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
    fun `서로 똑같이 들리는 방식이 없다`() = placements.forEach { placement ->
        val sample = ChordSample.Linked(POSSIBLE_PROGRESSIONS[1])
        val patternsByNotes = ChordPattern.entries.groupBy {
            performChords(sample, it, MelodyInstrument.LEAD, placement = placement).notes.toSet()
        }

        assertTrue("${patternsByNotes.values.filter { it.size > 1 }}", patternsByNotes.size == ChordPattern.entries.size)
    }
}
