package com.kintmin.domain.chord_studio.model

import com.kintmin.domain.chord_studio.rule.recommendNextChords
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Test

class ChordProgressionTest {

    @Test
    fun `시작음을 옮기면 모든 화음이 같은 거리만큼 옮겨진다`() {
        val inC = ChordProgression(ChordKind.MAJOR).let { it + recommendNextChords(it).last() }.let { it + recommendNextChords(it).last() }

        PitchName.COMMON.forEach { start ->
            val moved = inC.copy(start = start).chords

            assertEquals(inC.chords.map { it.kind }, moved.map { it.kind })
            assertEquals(
                "$start",
                inC.chords.map { (it.root.pitchClass + start.pitchClass) % 12 },
                moved.map { it.root.pitchClass },
            )
        }
    }
}
