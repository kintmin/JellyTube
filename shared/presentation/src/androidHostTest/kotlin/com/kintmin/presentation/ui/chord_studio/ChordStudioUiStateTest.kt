package com.kintmin.presentation.ui.chord_studio

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.PhraseGoal
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SoundDirection
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.rule.chordPlacementAt
import com.kintmin.domain.chord_studio.rule.harmonize
import com.kintmin.domain.chord_studio.rule.impression
import com.kintmin.domain.chord_studio.rule.performChords
import com.kintmin.domain.chord_studio.rule.progression
import com.kintmin.domain.chord_studio.rule.removing
import com.kintmin.domain.chord_studio.rule.reopening
import com.kintmin.domain.chord_studio.rule.songOver
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.ChoosingWay
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.Stage
import com.kintmin.presentation.ui.chord_studio.ChordStudioUiState.StartingPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordStudioUiStateTest {

    @Test
    fun `다음 화음으로 끌고 가는 화음은 어느 느낌을 골라도 권한다`() {
        val progression = ChordStudioUiState().songOf(SongTheme.SUMMER_FESTIVAL).progression
        val state = ChordStudioUiState(stage = Stage.LINKING, progression = progression, selectedLink = 1)

        assertEquals(2, state.approaches.size)
        ChordFeeling.entries.forEach { assertEquals("$it", state.approaches, state.copy(feeling = it).approaches) }
    }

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

    /** [flow] 를 테마의 곡으로 붙인 바로 뒤. 거기서 [melodyAt] 의 멜로디가 이어진다. */
    private fun afterPasting(flow: ThemeFlow, melodyAt: (Int) -> List<MelodyNote> = { emptyList() }): ChordStudioUiState {
        val pasted = performChords(flow.theme.songOver(flow.progression, placement = null), ChordPattern.BLOCK, MelodyInstrument.LEAD).score
        val endTick = pasted.chordSections.single().endTick
        val score = pasted.copy(layers = pasted.layers + MelodyNoteLayer(MelodyInstrument.LEAD, melodyAt(endTick)))
        return ChordStudioUiState(placement = chordPlacementAt(score, score.msOf(endTick), openedLayerIndex = null))
    }

    /** 곡의 음만 보고 어림하면 다른 조로 읽히는 흐름이다. */
    private val pastedFlow = ThemeFlow.BLACK_GATE
    private val afterPasted = afterPasting(pastedFlow)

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
        assertEquals(SongTheme.LAST_BATTLE.feeling, state.feelingSoFar)
    }

    @Test
    fun `앞에 붙여 둔 곡을 이을 때는 손에 든 테마가 아니라 그 곡의 느낌을 잇는다`() {
        val held = SongTheme.FIRST_SNOW
        val nexts = afterPasted.copy(theme = held, progression = held.flows.first().progression).nextChords.matching

        assertTrue(nexts.isNotEmpty())
        assertTrue(nexts.all { pastedFlow.theme.feeling in it.impression.feelings })
    }

    @Test
    fun `앞에 붙여 둔 곡 뒤에서는 손에 든 곡이 아니라 그 곡의 처음과 그 테마의 흐름을 넷씩 권한다`() {
        // 느낌이 같은 테마가 또 있어, 느낌만 보고 고르면 그 흐름이 섞인다.
        val pasted = ThemeFlow.SINGING_TOGETHER
        val held = SongTheme.LAST_BATTLE
        val phrases = afterPasting(pasted).copy(theme = held, progression = held.flows.first().progression).phrases

        assertEquals(pasted.progression.chords.take(4), phrases.single { it.goal == PhraseGoal.OPENING }.links.map { it.chord })
        assertEquals(setOf(pasted.theme), phrases.mapNotNull { it.flow?.theme }.toSet())
    }

    @Test
    fun `테마에서 시작한 곡은 넷씩, 화음에서 시작한 곡은 하나씩 잇는 것부터 권하고, 고른 것이 그보다 먼저다`() {
        val themed = linkingDream.copy(theme = SongTheme.LAST_BATTLE)

        listOf(themed, afterPasted).forEach { assertEquals(ChoosingWay.PHRASE, it.choosingWay) }
        assertEquals(ChoosingWay.CHORD, linkingDream.choosingWay)
        listOf(themed, afterPasted, linkingDream).forEach { state ->
            ChoosingWay.entries.forEach { assertEquals(it, state.copy(chosenWay = it).choosingWay) }
        }
    }

    @Test
    fun `아직 들은 것이 없으면 지금 보이는 목록의 첫째로 바꾼 소리를 들려준다`() {
        val phrases = afterPasted.copy(startingPoint = StartingPoint.CHORD)
        val chords = phrases.copy(chosenWay = ChoosingWay.CHORD)
        val afterDrawn = phrases.copy(placement = phrases.placement?.copy(precedingSong = null), chosenWay = ChoosingWay.PHRASE)

        assertEquals(phrases.previewOf(phrases.phrases.first()), phrases.firstSample)
        assertEquals(ChordSample.Linked(checkNotNull(afterDrawn.soFar) + afterDrawn.phrases.first()), afterDrawn.firstSample)
        assertEquals(chords.previewOf(chords.nextChords.matching.first()), chords.firstSample)
        assertEquals(ChordSample.Single(fromChord.directChord), fromChord.copy(chosenWay = ChoosingWay.DIRECT).firstSample)
    }

    @Test
    fun `직접 고르기는 처음에도 이을 때도 바꿀 때도 고를 수 있고, 넷씩은 맨 뒤에 이을 때만 고를 수 있다`() {
        val replacing = linkingDream.copy(selectedLink = 0)

        listOf(fromChord, replacing).forEach { assertEquals(listOf(ChoosingWay.CHORD, ChoosingWay.DIRECT), it.choosingWays) }
        assertEquals(ChoosingWay.entries, linkingDream.choosingWays)
        listOf(fromChord, linkingDream, replacing).forEach {
            assertEquals(ChoosingWay.DIRECT, it.copy(chosenWay = ChoosingWay.DIRECT).choosingWay)
        }
    }

    @Test
    fun `높낮이를 고르면 직접 고른 화음도 그쪽에 놓고, 처음 고르는 화음에는 이을 데가 없다`() {
        assertEquals(SoundDirection.UP, linkingDream.copy(nextDirection = SoundDirection.UP).directNext?.direction)
        assertNull(fromChord.directNext)
    }

    @Test
    fun `이을 자리에 멜로디가 있거나 이미 이은 화음을 바꾸는 동안에는 넷씩을 골라 두었어도 하나씩 권한다`() {
        val underMelody = afterPasting(pastedFlow) { start -> List(4) { MelodyNote(start + it * BEAT, BEAT, midi = 72 + it) } }

        listOf(underMelody, linkingDream.copy(theme = SongTheme.LAST_BATTLE, selectedLink = 0)).forEach {
            assertEquals(ChoosingWay.CHORD, it.copy(chosenWay = ChoosingWay.PHRASE).choosingWay)
        }
    }

    @Test
    fun `앞에 붙여 둔 곡을 이을 때는 고른 뒤 그 화음이 울릴 동안의 멜로디에 맞춰 권한다`() {
        val waltz = ThemeFlow.FADED_SUMMER
        val state = afterPasting(waltz) { start -> List(6) { MelodyNote(start + it * BEAT, BEAT, midi = 72 + it) } }
        val chosen = state.previewOf(state.nextChords.matching.first()) as ChordSample.Varied

        val linked = state.copy(stage = Stage.LINKING, progression = chosen.progression, chosenVariation = chosen.variation)
        assertNotNull(state.melody)
        assertEquals(linked.copy(selectedLink = 0).melody, state.melody)
    }

    @Test
    fun `느낌마다 보이는 수는 그것을 골랐을 때 고를 화음 수와 같다`() {
        fun countOf(state: ChordStudioUiState) = if (state.soFar == null) state.chords.size else state.nextChords.matching.size
        val replacing = linkingDream.copy(progression = SongTheme.NIGHT_DRIVE.flows.first().progression, selectedLink = 2)
        val raising = linkingDream.copy(nextDirection = SoundDirection.UP)
        listOf(ChordStudioUiState(), linkingDream, raising, afterDream, replacing).forEach { state ->
            ChordFeeling.entries.forEach { feeling ->
                assertEquals("$feeling", countOf(state.copy(feeling = feeling)), state.chordCount(feeling))
            }
        }
    }

    @Test
    fun `다음 화음의 높낮이는 이은 화음을 고르는 동안 따르지 않고, 거기서는 그 화음에 고른 것을 보인다`() {
        val flow = SongTheme.NIGHT_DRIVE.flows.first().progression
        val raised = flow.copy(links = flow.links.mapIndexed { index, link -> if (index == 1) link.copy(direction = SoundDirection.UP) else link })
        val state = linkingDream.copy(progression = raised, nextDirection = SoundDirection.DOWN)

        assertEquals(SoundDirection.DOWN, state.direction)
        assertEquals(listOf(null, SoundDirection.UP, null), (0..2).map { state.copy(selectedLink = it).direction })
        assertTrue(state.nextChords.matching.isNotEmpty() && state.nextChords.matching.all { it.direction == SoundDirection.DOWN })
        assertTrue(state.copy(selectedLink = 1).run { nextChords.matching + approaches.values }.all { it.direction == SoundDirection.UP })
    }

    private val fromChord = ChordStudioUiState(startingPoint = StartingPoint.CHORD)

    @Test
    fun `화음은 모두 고른 시작음에서 시작하고, 함께 울릴 멜로디가 있으면 거기 어울리는 음에서 시작한다`() {
        assertEquals(setOf(0), fromChord.chords.map { it.root.pitchClass }.toSet())
        PitchName.COMMON.forEach { start ->
            assertEquals("$start", setOf(start.pitchClass), fromChord.copy(start = start).chords.map { it.root.pitchClass }.toSet())
        }
        val underMelody = inFSharp.copy(startingPoint = StartingPoint.CHORD, start = PitchName(PitchLetter.D))
        assertEquals(6, underMelody.chords.first { it.kind == ChordKind.MAJOR }.root.pitchClass)
    }

    @Test
    fun `시작음은 화음부터 새로 시작할 때만 고르고, 앞 화음이나 함께 울릴 멜로디가 있으면 고르지 않는다`() {
        assertTrue(fromChord.canChooseStart)
        assertFalse(fromChord.copy(startingPoint = StartingPoint.THEME).canChooseStart)
        listOf(inFSharp, afterPasted, afterDream, linkingDream).forEach {
            assertFalse(it.copy(startingPoint = StartingPoint.CHORD).canChooseStart)
        }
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
        val placement = checkNotNull(afterPasted.placement)
        val drawn = afterPasted.copy(placement = placement.copy(score = placement.score.copy(chordSections = emptyList())))

        assertEquals(pastedFlow.progression.tonic, afterPasted.songOf(pastedFlow.theme).progression.tonic)
        (SongTheme.entries - pastedFlow.theme).forEach { assertEquals(drawn.songOf(it), afterPasted.songOf(it)) }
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
    fun `어느 단계에서 뒤로 가도 지나온 단계를 거치지 않고 고르던 자리로 가고, 다시 연 화음은 바로 곡으로 돌아간다`() {
        val making = reopened.copy(placement = null)
        (Stage.entries - Stage.CHOOSING).forEach { stage ->
            assertEquals("$stage", Stage.CHOOSING, making.copy(stage = stage).previousStage)
            assertNull("$stage", reopened.copy(stage = stage).previousStage)
        }
        assertNull(making.copy(stage = Stage.CHOOSING).previousStage)
    }

    @Test
    fun `화음 하나를 고치는 중이거나 테마가 아니라 화음에서 시작했으면 고르는 줄을 접지 않는다`() {
        val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
        val state = ChordStudioUiState(stage = Stage.LINKING, theme = SongTheme.RAINY_WINDOW, progression = song.progression, tune = song.tune)

        assertTrue(state.isSongOptionsFolded)
        assertFalse(state.copy(selectedLink = 1).isSongOptionsFolded)
        assertFalse(state.copy(theme = null).isSongOptionsFolded)
        assertFalse(state.copy(placement = inFSharp.placement).isSongOptionsFolded)
    }

    @Test
    fun `얹어 둔 멜로디를 바꾸려고 연 목록에서 뒤로 가면 다듬던 데로 돌아온다`() {
        val song = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
        val state = ChordStudioUiState(stage = Stage.CHOOSING_TUNE, progression = song.progression, tune = song.tune)

        assertEquals(Stage.EDITING_TUNE, state.previousStage)
        assertEquals(Stage.CHOOSING, state.copy(tune = null).previousStage)
    }

    @Test
    fun `만들던 것이 있으면 저장하지 않고 나갈 때 사라질 것이 있고, 만들던 곡에 붙이려던 것은 나가도 남는다`() {
        val making = ChordStudioUiState(stage = Stage.CHOOSING, progression = ChordProgression(ChordKind.MAJOR))

        assertTrue(making.isDirty)
        assertFalse(ChordStudioUiState().isDirty)
        assertFalse(making.copy(placement = afterPasted.placement).isDirty)
    }

    @Test
    fun `펼치면 고른 흐름으로 벗어나고, 고르지 않았거나 이 곡에 권하지 않는 흐름이면 첫째로 벗어난다`() {
        val (progression, variation, tune, theme) = ChordStudioUiState().songOf(SongTheme.RAINY_WINDOW)
        val state = ChordStudioUiState(theme = theme, progression = progression, chosenVariation = variation, tune = tune)
        val expected = state.contrasts.associateBy { it.flow as ThemeFlow? } +
            listOf(null, SongTheme.LAST_BATTLE.flows.first()).associateWith { state.contrasts.first() }

        expected.forEach { (chosen, contrast) ->
            val choosing = state.copy(chosenContrast = chosen)

            assertEquals(contrast, choosing.contrast)
            val away = checkNotNull(choosing.arranged).parts.first { it.kind == SongPartKind.CONTRAST }
            assertEquals(contrast.progression, away.song.progression)
        }
    }

    private companion object {
        const val BEAT = MelodyNote.TICKS_PER_BEAT
    }
}
