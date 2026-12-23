package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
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

    private val samples = ChordKind.entries.map { ChordSample.Single(it) } + ChordConnection.entries.map { ChordSample.Connected(it) }

    private val ChordPerformance.notes: List<MelodyNote> get() = (score.layers.single() as MelodyNoteLayer).notes

    private fun forEachPerformance(check: (name: String, performance: ChordPerformance) -> Unit) = samples.forEach { sample ->
        ChordPattern.entries.forEach { pattern -> check("$sample $pattern", performChords(sample, pattern, MelodyInstrument.LEAD)) }
    }

    @Test
    fun `어떻게 쳐도 악기가 한꺼번에 낼 수 있는 음 수를 넘지 않는다`() = forEachPerformance { name, performance ->
        val mostAtOnce = performance.notes.maxOf { note ->
            performance.notes.count { it.startTick <= note.startTick && note.startTick < it.endTick }
        }

        assertTrue("$name: $mostAtOnce", mostAtOnce <= ChipSynth.VOICE_COUNT)
    }

    @Test
    fun `치는 방식은 화음의 음을 빠뜨리지도 더하지도 않는다`() = forEachPerformance { name, performance ->
        val expected = performance.sample.chords.map { chord -> chord.map { it.midi % 12 }.toSet() }

        val heard = performance.notes.groupBy({ performance.chordAt(performance.score.msOf(it.startTick)) }, { it.midi % 12 })

        performance.sample.chords.forEachIndexed { index, chord -> assertEquals(name, expected[index], heard[chord]?.toSet()) }
    }
}
