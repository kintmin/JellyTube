package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.melody_studio.rule.ChipSynth
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordStack
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordVoicerTest {

    /** 다섯 옥타브 건반. 이보다 낮거나 높으면 작은 스피커에서 음 높이가 들리지 않는다. */
    private val keys = 36..96

    private val progressions = ChordKind.entries.flatMap { first ->
        val start = ChordProgression(first)
        recommendNextChords(start).flatMap { next -> PitchName.COMMON.map { (start + next).startingOn(it) } }
    }

    private fun forEachVoicedChord(check: (chord: Chord, pitches: List<Pitch>) -> Unit) = progressions.forEach { progression ->
        progression.chords.zip(voiceChords(progression.chords)).forEach { (chord, pitches) -> check(chord, pitches) }
    }

    @Test
    fun `어느 음에서 시작해 이어도 건반 안에서 악기가 낼 수 있는 만큼만 울린다`() = forEachVoicedChord { chord, pitches ->
        val midis = pitches.map { it.midi }

        assertTrue("$chord $midis", midis.all { it in keys })
        assertTrue("$chord $midis", midis.size <= ChipSynth.VOICE_COUNT)
        assertEquals("$chord", midis.sorted().distinct(), midis)
    }

    @Test
    fun `자리를 바꿔도 화음의 음을 빠뜨리지도 더하지도 않는다`() = forEachVoicedChord { chord, pitches ->
        assertEquals("$chord", chord.pitchClasses, pitches.map { it.midi % 12 }.toSet())
    }

    @Test
    fun `3도로 쌓은 화음은 근음이 맨 아래에서 울리고 다른 화음은 벌린 모양을 지킨다`() = forEachVoicedChord { chord, pitches ->
        if (chord.kind.stack == ChordStack.THIRDS) {
            assertEquals("$chord", chord.root, pitches.first().name)
        } else {
            assertEquals("$chord", chord.kind.pitchesFrom(pitches.first()), pitches)
        }
    }

    @Test
    fun `벌린 모양을 지키는 화음을 평행 이동하면 모든 음이 한 걸음만 옮겨진다`() {
        val step = Interval.MAJOR_SECOND
        ChordKind.entries.filter { it.stack != ChordStack.THIRDS }.map { Chord(PitchName(PitchLetter.C), it) }.forEach { chord ->
            val (before, after) = voiceChords(listOf(chord, chord.copy(root = chord.root + step)))

            assertEquals("$chord", before.map { it.midi + step.semitones }, after.map { it.midi })
        }
    }

    @Test
    fun `만들던 곡의 앞 화음에서 이어 치고 앞 화음은 다시 치지 않는다`() = POSSIBLE_PROGRESSIONS.map { it.chords }.filter { it.size > 1 }.forEach { chords ->
        val following = ChordSample.Linked(progressionOf(chords.drop(1), preceding = chords.take(1)))

        assertEquals("$chords", voiceChords(chords).drop(1), following.chords)
    }

    @Test
    fun `3화음끼리 나눠 가진 음은 제자리에 둔다`() {
        val triads = setOf(ChordKind.MAJOR, ChordKind.MINOR)
        progressions.map { it.chords }.filter { chords -> chords.all { it.kind in triads } }.forEach { chords ->
            val (before, after) = voiceChords(chords).map { pitches -> pitches.drop(1).map { it.midi } }

            val shared = before.filter { it % 12 in chords.last().pitchClasses }

            assertTrue("$chords $before $after", after.containsAll(shared))
        }
    }
}
