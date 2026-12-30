package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordProgressionTest {

    @Test
    fun `시작음을 옮기면 모든 화음이 같은 거리만큼 옮겨진다`() {
        val inC = ChordProgression(ChordKind.MAJOR).let { it + recommendNextChords(it).last() }.let { it + recommendNextChords(it).last() }

        PitchName.COMMON.forEach { start ->
            val moved = inC.startingOn(start).chords

            assertEquals(inC.chords.map { it.kind }, moved.map { it.kind })
            assertEquals(
                "$start",
                inC.chords.map { (it.root.pitchClass + start.pitchClass) % 12 },
                moved.map { it.root.pitchClass },
            )
        }
    }

    @Test
    fun `시작하던 음으로 옮기면 화음의 이름까지 그대로다`() {
        val aFlatMinor = Chord(PitchName(PitchLetter.A, accidental = -1), ChordKind.MINOR)
        val progression = ChordProgression(ChordKind.MINOR) + LinkedChord(aFlatMinor, move = null)

        assertEquals(progression, progression.startingOn(PitchName(PitchLetter.C)))
    }

    @Test
    fun `으뜸화음이 아닌 데서 시작하는 흐름을 옮기면 조도 화음과 같은 거리만큼 옮겨진다`() {
        val fromSecond = ChordProgression(Chord(PitchName(PitchLetter.D), ChordKind.MINOR_7))
            .copy(tonality = Tonality(PitchName(PitchLetter.C), Scale.IONIAN))

        PitchName.COMMON.forEach { root ->
            listOf(fromSecond.startingOn(root), fromSecond.movedTo(root)).forEach { moved ->
                assertEquals("$root", 2, (moved.chords.first().root.pitchClass - moved.tonic.pitchClass).mod(12))
                assertEquals("$root", Scale.IONIAN, moved.tonality?.scale)
            }
            assertEquals("$root", root.pitchClass, fromSecond.movedTo(root).tonic.pitchClass)
        }
    }
}
