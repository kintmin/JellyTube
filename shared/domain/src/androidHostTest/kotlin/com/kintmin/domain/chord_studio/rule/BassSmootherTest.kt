package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BassSmootherTest {

    private val progressions = POSSIBLE_PROGRESSIONS + ThemeFlow.entries.map { it.progression }

    private fun chord(root: PitchLetter, kind: ChordKind) = Chord(PitchName(root), kind)

    private val ChordProgression.basses: List<String> get() = chords.map { it.bass.letter.name }

    /** 화음이 바뀔 때마다 베이스가 움직인 반음 수. */
    private val ChordProgression.bassMoves: List<Int>
        get() = voicedProgressionOf(ChordSample.Linked(this)).chords.zipWithNext { from, to -> to.bass - from.bass }

    @Test
    fun `도, 솔, 라단조를 이으면 가운데 화음의 베이스가 시를 짚어 도, 시, 라로 내려온다`() {
        val progression = progressionOf(
            listOf(chord(PitchLetter.C, ChordKind.MAJOR), chord(PitchLetter.G, ChordKind.MAJOR), chord(PitchLetter.A, ChordKind.MINOR)),
        )

        assertEquals(listOf("C", "B", "A"), progression.withSmoothBass.basses)
        assertEquals(progression, progression.withSmoothBass.withRootBass)
    }

    @Test
    fun `베이스를 부드럽게 이어도 화음은 그대로고, 처음과 끝, 모양이 곧 그 화음인 것은 근음을 짚는다`() = progressions.forEach { progression ->
        val smooth = progression.withSmoothBass

        assertEquals(progression, smooth.withRootBass)
        (listOf(smooth.chords.first(), smooth.chords.last()) + smooth.chords.filter { it.kind.isDefinedByShape })
            .forEach { assertTrue("$smooth", !it.isSlash) }
    }

    @Test
    fun `베이스를 부드럽게 이으면 어느 테마의 흐름에서도 4도 넘게 뛰는 자리가 늘지 않고, 모두 합치면 절반 아래로 준다`() {
        val counts = ThemeFlow.entries.map { flow ->
            listOf(flow.progression, flow.progression.withSmoothBass).map { it.bassMoves.count { move -> abs(move) > 4 } }
        }

        counts.forEachIndexed { index, (leaps, smoothLeaps) -> assertTrue("${ThemeFlow.entries[index]}", smoothLeaps <= leaps) }
        assertTrue("$counts", counts.sumOf { it.last() } * 2 < counts.sumOf { it.first() })
    }

    @Test
    fun `7도를 짚은 베이스는 다음 화음에서 한 걸음 내려간다`() = progressions.map { it.withSmoothBass }.forEach { progression ->
        progression.chords.zip(progression.bassMoves) { chord, move ->
            if (chord.bassInterval.steps == 6) assertTrue("$progression", move in -2..-1)
        }
    }
}
