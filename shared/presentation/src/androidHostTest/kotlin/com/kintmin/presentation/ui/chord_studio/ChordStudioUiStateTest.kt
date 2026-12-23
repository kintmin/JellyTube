package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.model.MelodyScore.Companion.TICKS_PER_BAR
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordStudioUiStateTest {

    private val linkingDream = ChordStudioUiState(stage = Stage.LINKING, progression = ChordProgression(ChordKind.DREAM))

    /** 마디마다 F♯, A♯, C♯ 이 울리는 곡의 둘째 마디. */
    private val inFSharp = ChordStudioUiState(
        placement = ChordPlacement(
            score = MelodyScore(
                layers = listOf(
                    MelodyNoteLayer(
                        MelodyInstrument.LEAD,
                        (0..1).flatMap { bar -> listOf(66, 70, 73).map { MelodyNote(bar * TICKS_PER_BAR, TICKS_PER_BAR, it) } },
                    ),
                ),
            ),
            layerIndex = null,
            startTick = TICKS_PER_BAR,
        ),
    )
    private val afterDream = inFSharp.copy(
        placement = inFSharp.placement?.copy(preceding = listOf(Chord(PitchName(PitchLetter.F, 1), ChordKind.DREAM))),
    )

    @Test
    fun `고른 느낌은 첫 화음을 고른 뒤에도 이을 화음에 이어진다`() {
        val nexts = linkingDream.copy(feeling = ChordFeeling.SCARY).nextChords.matching

        assertTrue(nexts.isNotEmpty())
        assertTrue(nexts.all { ChordFeeling.SCARY in it.impression.feelings })
    }

    @Test
    fun `느낌을 고르지 않아도 드림 코드 다음에는 그 느낌의 화음을 먼저 권한다`() = listOf(linkingDream, afterDream).forEach { state ->
        val nexts = state.nextChords.matching

        assertTrue(nexts.isNotEmpty())
        assertTrue(nexts.all { ChordKind.DREAM.impression.feelings.first() in it.impression.feelings })
    }

    @Test
    fun `느낌이나 시대, 장르마다 보이는 수는 그것을 골랐을 때 고를 화음 수와 같다`() {
        fun countOf(state: ChordStudioUiState) = if (state.soFar == null) state.chords.size else state.nextChords.matching.size
        listOf(ChordStudioUiState(), linkingDream, afterDream).forEach { state ->
            ChordFeeling.entries.forEach { feeling ->
                assertEquals("$feeling", countOf(state.copy(feeling = feeling)), state.chordCount(feeling = feeling))
            }
            (ChordEra.entries + ChordGenre.entries).forEach { style ->
                assertEquals("$style", countOf(state.copy(style = style)), state.chordCount(style = style))
            }
        }
    }

    @Test
    fun `화음은 모두 도에서 시작하고, 만들던 곡에서는 그 곡에 어울리는 음에서 시작한다`() {
        assertEquals(setOf(0), ChordStudioUiState().chords.map { it.root.pitchClass }.toSet())
        assertEquals(6, inFSharp.chords.first { it.kind == ChordKind.MAJOR }.root.pitchClass)
    }

    @Test
    fun `시대나 장르의 예도 만들던 곡의 앞 화음에 잇는다`() {
        val example = afterDream.inSong(ChordGenre.POP.example.progression)

        assertEquals(afterDream.placement?.preceding, example.preceding)
    }
}
