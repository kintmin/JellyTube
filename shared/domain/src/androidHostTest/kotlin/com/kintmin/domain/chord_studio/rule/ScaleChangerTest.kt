package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScaleChangerTest {

    @Test
    fun `물들인 화음은 그 음계의 음만 쓰고 그 음계임을 알 수 있는 음을 들려준다`() = POSSIBLE_VOICES.forEach { voices ->
        Scale.entries.forEach { scale ->
            val heard = voices.movedInto(scale).flatMap { it.pitchClasses }.map { (it - voices.tonic).mod(12) }.toSet()

            assertTrue("$scale $heard", scale.pitchClasses.containsAll(heard))
            assertTrue("$scale $heard", scale.characteristic == null || scale.characteristic!!.semitones in heard)
        }
    }

    @Test
    fun `반음으로 붙은 화음을 음이 적은 음계로 옮겨도 한 음으로 뭉치지 않는다`() {
        val home = Chord(PitchName(PitchLetter.C), ChordKind.MAJOR)
        PitchName.COMMON.forEach { root ->
            ChordKind.entries.forEach { kind ->
                val voices = voicedProgressionOf(ChordSample.Linked(progressionOf(listOf(home, Chord(root, kind)))))
                Scale.entries.forEach { scale ->
                    assertTrue("$root $kind $scale", voices.movedInto(scale).all { it.pitchClasses.size > 1 })
                }
            }
        }
    }

    @Test
    fun `화음 사이를 잇는 음도 옮긴 음계의 이웃에서 고른다`() = Scale.entries.forEach { scale ->
        val changed = voiced(C_MAJOR).changedBy(ScaleChange(scale))
        val keys = (60..84).filter { it % 12 in scale.pitchClasses }

        keys.zipWithNext().filter { (low, high) -> high - low <= 2 }.forEach { (low, high) ->
            assertEquals("$scale $low", high, changed.stepFrom(low, isAbove = true))
        }
    }

    @Test
    fun `일곱 음 음계로 옮겨도 화음의 짜임은 남는다`() {
        val triads = listOf(listOf(0, 2, 4), listOf(3, 5, 0), listOf(4, 6, 1), listOf(5, 0, 2))
        fun keysOf(triad: List<Int>, scale: Scale) = triad.map { 60 + scale.degrees[it].semitones }
        val major = voiced(*triads.map { keysOf(it, Scale.IONIAN) }.toTypedArray())

        Scale.entries.filter { it.degrees.size == 7 }.forEach { scale ->
            val expected = triads.map { triad -> keysOf(triad, scale).map { it % 12 }.toSet() }
            assertEquals("$scale", expected, major.movedInto(scale).map { it.pitchClasses })
        }
    }
}
