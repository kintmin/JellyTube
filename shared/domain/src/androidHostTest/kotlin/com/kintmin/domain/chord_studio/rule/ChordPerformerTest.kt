package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.rule.ChipSynth
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordPerformerTest {

    private val linked = ChordProgression(ChordKind.MAJOR).let { it + recommendNextChords(it).first() }
    private val samples: List<ChordSample> = ChordKind.entries.map { ChordSample.Single(it) } +
        ChordConnection.entries.map { ChordSample.Connected(it) } +
        ChordSample.Linked(linked)

    private val ChordPerformance.notes: List<MelodyNote> get() = (score.layers.single() as MelodyNoteLayer).notes

    private fun forEachPerformance(check: (name: String, sample: ChordSample, performance: ChordPerformance) -> Unit) =
        samples.forEach { sample ->
            ChordPattern.entries.forEach { check("$sample $it", sample, performChords(sample, it, MelodyInstrument.LEAD)) }
        }

    @Test
    fun `어떻게 쳐도 악기가 한꺼번에 낼 수 있는 음 수를 넘지 않는다`() = forEachPerformance { name, _, performance ->
        val mostAtOnce = performance.notes.maxOf { note ->
            performance.notes.count { it.startTick <= note.startTick && note.startTick < it.endTick }
        }

        assertTrue("$name: $mostAtOnce", mostAtOnce <= ChipSynth.VOICE_COUNT)
    }

    @Test
    fun `치는 방식은 화음의 음을 빠뜨리지도 더하지도 않는다`() = forEachPerformance { name, sample, performance ->
        val heard = performance.notes.groupBy({ performance.chordIndexAt(performance.score.msOf(it.startTick)) }, { it.midi % 12 })

        sample.chords.forEachIndexed { index, chord ->
            assertEquals(name, chord.map { it.midi % 12 }.toSet(), heard[index]?.toSet())
        }
    }
}
