package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.rule.example
import com.kintmin.domain.chord_studio.rule.harmonize
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.removing
import com.kintmin.domain.chord_studio.rule.reopening
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordStudioUiStateTest {

    private val linkingDream = ChordStudioUiState(stage = Stage.LINKING, progression = ChordProgression(ChordKind.DREAM))

    private val barTick = MelodyScore().ticksPerBar

    /** 마디마다 F♯, A♯, C♯ 이 울리는 곡의 둘째 마디. */
    private val inFSharp = ChordStudioUiState(
        placement = ChordPlacement(
            score = MelodyScore(
                layers = listOf(
                    MelodyNoteLayer(
                        MelodyInstrument.LEAD,
                        (0..1).flatMap { bar -> listOf(66, 70, 73).map { MelodyNote(bar * barTick, barTick, it) } },
                    ),
                ),
            ),
            layerIndex = null,
            startTick = barTick,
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
    fun `느낌을 고르지 않으면 첫 화음보다 테마의 느낌을 먼저 잇는다`() {
        val state = linkingDream.copy(theme = SongTheme.LAST_BATTLE)

        assertTrue(state.nextChords.matching.isNotEmpty())
        assertTrue(state.nextChords.matching.all { SongTheme.LAST_BATTLE.feeling in it.impression.feelings })
        assertEquals(SongTheme.LAST_BATTLE.feeling, state.tuneFeeling)
    }

    @Test
    fun `느낌이나 시대, 장르마다 보이는 수는 그것을 골랐을 때 고를 화음 수와 같다`() {
        fun countOf(state: ChordStudioUiState) = if (state.soFar == null) state.chords.size else state.nextChords.matching.size
        val replacing = linkingDream.copy(progression = SongTheme.NIGHT_DRIVE.flows.first().progression, selectedLink = 2)
        listOf(ChordStudioUiState(), linkingDream, afterDream, replacing).forEach { state ->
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
    fun `이은 화음을 고르면 그 화음과 함께 울릴 멜로디에 맞춰 권한다`() {
        val inC = listOf(60, 64, 67).map { MelodyNote(2 * barTick, barTick, it) }
        val placement = checkNotNull(inFSharp.placement)
        val melody = placement.score.layers.single() as MelodyNoteLayer
        val state = inFSharp.copy(
            placement = placement.copy(score = MelodyScore(layers = listOf(melody.copy(notes = melody.notes + inC)))),
            stage = Stage.LINKING,
            progression = SongTheme.NIGHT_DRIVE.flows.first().progression,
        )

        val roots = listOf(0, 1).map { state.copy(selectedLink = it).chordOf(ChordKind.MAJOR).root.pitchClass }
        assertEquals(listOf(6, 0), roots)
    }

    @Test
    fun `건반은 만들던 곡에 붙였을 때 울릴 자리를 보인다`() {
        val sample = ChordSample.Single(inFSharp.chords.first())
        val heard = performChords(sample, ChordPattern.BLOCK, MelodyInstrument.LEAD, placement = inFSharp.placement).score

        val keys = heard.layers.flatMap { (it as MelodyNoteLayer).notes }.map { it.midi }.toSet()
        assertEquals(keys, inFSharp.chordToShow(sample).map { it.midi }.toSet())
    }

    @Test
    fun `만들던 곡에 붙인 테마를 다시 고르면 그때의 으뜸음을 지키고, 다른 테마는 곡의 조로 옮긴다`() {
        val pasted = SongTheme.LAST_BATTLE
        val afterMelody = inFSharp.copy(placement = inFSharp.placement?.copy(startTick = 2 * barTick))
        val state = afterMelody.copy(theme = pasted, progression = pasted.flows.last().progression)

        assertEquals(state.progression?.tonic, state.songOf(pasted).progression.tonic)
        (SongTheme.entries - pasted).forEach { assertEquals(afterMelody.songOf(it), state.songOf(it)) }
    }

    @Test
    fun `멜로디가 있는 자리에서 테마를 고르면 테마의 흐름 대신 그 멜로디에서 찾은 화음을 깐다`() {
        val placement = checkNotNull(inFSharp.placement)

        SongTheme.entries.forEach { assertEquals(it.harmonize(placement), inFSharp.songOf(it)) }
    }

    private val reopened = run {
        val song = ChordSample.Varied(SongTheme.NIGHT_DRIVE.flows.first().progression, ChordVariation())
        val score = performChords(song, ChordPattern.BLOCK, MelodyInstrument.LEAD).score
        ChordStudioUiState(
            placement = score.reopening(score.chordSections.single()),
            stage = Stage.LINKING,
            progression = song.progression,
            chosenVariation = song.variation,
        )
    }

    @Test
    fun `다시 연 화음은 붙인 것과 다를 때만 반영할 것이 있다`() {
        assertFalse(reopened.isDirty)
        assertTrue(reopened.copy(progression = reopened.progression?.removing(1)).isDirty)
    }

    @Test
    fun `다시 연 화음에서 뒤로 가면 첫 화음을 고르는 자리를 거치지 않고 곡으로 돌아간다`() {
        assertNull(reopened.previousStage)
        assertEquals(Stage.LINKING, reopened.copy(stage = Stage.VARYING).previousStage)
        assertEquals(Stage.CHOOSING, reopened.copy(placement = null).previousStage)
    }

    @Test
    fun `시대나 장르의 예도 만들던 곡의 앞 화음에 잇는다`() {
        val example = afterDream.inSong(ChordGenre.POP.example.progression)

        assertEquals(afterDream.placement?.preceding, example.preceding)
    }
}
