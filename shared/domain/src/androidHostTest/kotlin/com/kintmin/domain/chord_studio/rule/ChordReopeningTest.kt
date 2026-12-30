package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChordReopeningTest {

    /** 새 프로젝트로 보낸 곡. */
    private fun sent(sample: ChordSample.Varied, hasTune: Boolean): MelodyScore {
        val tune = if (hasTune) recommendTunes(sample, placement = null, feeling = null, count = 1).first() else null
        return performChords(sample.copy(tune = tune), ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, Random(seed = 7)).score
    }

    /** 붙인 뒤에 사용자가 이리저리 손댄 곡들. */
    private fun MelodyScore.touched(): List<MelodyScore> {
        val section = chordSections.first()
        val lowMelody = MelodyNoteLayer(MelodyInstrument.LEAD, List(64) { MelodyNote(it * BEAT, BEAT, 62) })
        return listOf(
            this,
            copy(beatsPerBar = MelodyScore.BEATS_PER_BAR_OPTIONS.first { it != beatsPerBar }),
            copy(layers = layers + lowMelody),
            copy(layers = layers.map { (it as MelodyNoteLayer).copy(volume = 0.3f, isMuted = true) }),
        ) + layers.indices.map(::withoutLayer) +
            editingEachPart(section) { null } +
            editingEachPart(chordSections.last()) { it.copy(startTick = it.startTick + BEAT) }
    }

    @Test
    fun `고치지 않고 다시 놓으면 어떤 방식으로 친 것이든, 붙인 뒤에 곡을 어떻게 손댔든 곡이 그대로다`() =
        ChordPattern.entries.forEach { pattern ->
            listOf(true, false).forEach { hasTune ->
                val songs = EMPTY_SONGS.map { pasted(sampleOf(pattern), hasTune, it) } + sent(sampleOf(pattern), hasTune)
                songs.flatMap { it.touched() }.forEachIndexed { index, song ->
                    song.chordSections.forEach { section ->
                        assertEquals("$pattern $hasTune $index", song.inOrder, song.redoing(section).inOrder)
                    }
                }
            }
        }

    @Test
    fun `베이스를 바꾼 것도 고치지 않고 다시 놓으면 곡이 그대로다`() = (listOf(null) + ChordBassLine.entries).forEach { line ->
        val sample = sampleOf(ChordPattern.UP_AND_DOWN).run {
            copy(progression = progression.slashed, variation = variation.copy(bassLine = line))
        }

        pasted(sample, hasTune = true).touched().forEachIndexed { index, song ->
            song.chordSections.forEach { assertEquals("$line $index", song.inOrder, song.redoing(it).inOrder) }
        }
    }

    @Test
    fun `만들던 곡의 멜로디를 따라 바꾼 화음은 그 멜로디의 음을 품고, 부른 가락을 지워도 화음은 그대로다`() {
        val triads = listOf(PitchLetter.C, PitchLetter.F, PitchLetter.G, PitchLetter.C).map { Chord(PitchName(it), ChordKind.MAJOR) }
        val sample = ChordSample.Varied(progressionOf(triads), ChordVariation(ChordSubstitution.REHARMONIZATION))
        // 어느 화음에도 없는 음만 한 마디씩 길게 부른다.
        val keys = listOf(73, 78, 80, 75)
        val melody = MelodyNoteLayer(MelodyInstrument.LEAD, keys.mapIndexed { bar, key -> MelodyNote(bar * BAR, BAR, key) })
        val song = paste(sample, MelodyScore(layers = listOf(melody))).performance.score

        song.chordSections.single().soundingChords().zip(keys) { chord, key ->
            assertTrue("$chord $key", key % 12 in checkNotNull(chord).pitchClasses)
        }
        val sung = sent(sample, hasTune = true)
        val (named, unsung) = listOf(sung, sung.withoutLayer(sung.layers.lastIndex)).map { it.chordSections.single().soundingChords() }
        assertEquals(named, unsung)
    }

    @Test
    fun `만들던 곡의 멜로디를 따르는 변주도 붙인 뒤에 곡을 어떻게 손댔든 다시 놓으면 그대로다`() {
        val melody = MelodyNoteLayer(MelodyInstrument.LEAD, List(12) { MelodyNote(it * 2 * BEAT, BEAT, 72 + it % 5) })
        val following = listOf(ChordVariation(ChordSubstitution.REHARMONIZATION), ChordVariation(pattern = ChordPattern.CALL_AND_RESPONSE))

        following.forEach { variation ->
            val sample = sampleOf(ChordPattern.BLOCK).copy(variation = variation)
            val songs = listOf(paste(sample, MelodyScore(layers = listOf(melody))).performance.score, sent(sample, hasTune = true))
            assertTrue("$variation", songs.first().chordSections.single().setting.melody.isNotEmpty())
            songs.flatMap { it.touched() }.forEachIndexed { index, touched ->
                touched.chordSections.forEach { assertEquals("$variation $index", touched.inOrder, touched.redoing(it).inOrder) }
            }
        }
    }

    @Test
    fun `뒤 화음 위로 밀어 겹친 부분을 다시 놓아도 겹친 음이 두 번 적히지 않는다`() = ChordPattern.entries.forEach { pattern ->
        val song = pasted(sampleOf(pattern), hasTune = true)
        song.editingEachPart(song.chordSections.first()) { it.copy(startTick = it.startTick + BEAT) }.forEach { pushed ->
            assertEquals("$pattern", pushed.inOrder, pushed.redoing(pushed.chordSections.first()).inOrder)
        }
    }

    @Test
    fun `화음 하나를 바꾸면 그 앞의 화음과 나머지 곡은 그대로다`() = FAITHFUL_PATTERNS.forEach { pattern ->
        val song = pasted(sampleOf(pattern), hasTune = true)
        song.chordSections.forEach { section ->
            val changedLink = section.song.progression.links.lastIndex
            val chord = section.song.progression.chords.first { it.kind != section.song.progression.chords[changedLink].kind }
            val changed = song.redoing(section) { it.copy(progression = it.progression.replacing(changedLink, chord)) }

            val placed = changed.chordSections.first { it.startTick == section.startTick }
            val changedFrom = section.startTick + section.cues.first { it.chordIndex == changedLink }.startTick
            listOf(ChordRole.CHORDS, ChordRole.BASS).forEach { role ->
                val before = song.notesOf(section, role)
                val after = changed.notesOf(placed, role)
                assertEquals("$pattern", before.filter { it.startTick < changedFrom }, after.filter { it.startTick < changedFrom })
                assertNotEquals("$pattern", before, after)
            }
            assertEquals("$pattern", song.reopening(section).score.inOrder, changed.reopening(placed).score.inOrder)
        }
    }

    @Test
    fun `레이어나 음표를 지운 부분은 화음을 바꿔도 돌아오지 않고, 지운 가락 대신 새 가락은 얹을 수 있다`() {
        val song = pasted(sampleOf(ChordPattern.UP_AND_DOWN), hasTune = true)
        val section = song.chordSections.first()
        val tune = section.song.tune
        val erased = song.editingEachPart(section) { null }.zip(section.parts) { score, part -> part.role to score }
        val removed = section.parts.map { it.role to song.withoutLayer(checkNotNull(it.layerIndex)) }

        (erased + removed).forEach { (role, score) ->
            val left = score.chordSections.first()
            val changed = score.redoing(left) { it.copy(progression = it.progression.replacing(0, it.progression.chords[1])) }
            assertEquals("$role", null, changed.chordSections.last().layerIndexOf(role))
            assertEquals("$role", score.layers.size, changed.layers.size)

            val sung = score.redoing(left) { it.copy(tune = tune) }.chordSections.last()
            assertNotEquals("$role", null, sung.layerIndexOf(ChordRole.TUNE))
        }
    }

    @Test
    fun `더 이은 화음은 제 레이어에 이어지고, 늘어난 데에 다른 음표가 있는 부분만 같은 소리의 새 레이어로 옮긴다`() {
        val song = pasted(sampleOf(ChordPattern.UP_AND_DOWN), hasTune = true)
            .let { it.copy(layers = it.layers.map { layer -> (layer as MelodyNoteLayer).copy(volume = 0.3f) }) }
        val (first, last) = song.chordSections

        fun ChordSection.extended(): MelodyScore = song.redoing(this) {
            it.copy(progression = it.progression + it.progression.links.first())
        }
        val atEnd = last.extended()
        assertEquals(song.layers.size, atEnd.layers.size)
        assertTrue(atEnd.chordSections.last().endTick > last.endTick)

        // 첫 흐름을 늘리면 뒤 흐름의 세 부분과 모두 겹친다.
        val inMiddle = first.extended()
        assertEquals(song.reopening(first).score.inOrder.layers, inMiddle.inOrder.layers.take(song.layers.size))
        val moved = inMiddle.layers.drop(song.layers.size).map { it as MelodyNoteLayer }
        val old = first.parts.map { song.layers[checkNotNull(it.layerIndex)] as MelodyNoteLayer }
        assertEquals(old.map { it.instrument to it.volume }, moved.map { it.instrument to it.volume })
        assertEquals(moved.indices.map { song.layers.size + it }, inMiddle.chordSections.last().parts.map { it.layerIndex })
    }

    @Test
    fun `치는 방식을 바꾸면 지금 곡의 박자로 새로 친다`() {
        val song = pasted(sampleOf(ChordPattern.UP_AND_DOWN), hasTune = false).copy(beatsPerBar = 3)
        val section = song.chordSections.first()

        val changed = song.redoing(section) { it.copy(variation = it.variation.copy(pattern = ChordPattern.PULSE)) }.chordSections.last()

        assertEquals(6 * 3 * BEAT, changed.lengthTick)
    }

    @Test
    fun `붙인 뒤에 곡의 박자를 바꿔도 붙일 때의 박자로 치고, 화음마다 그 화음이 울리는 동안의 멜로디를 듣는다`() {
        val pattern = ChordPattern.UP_AND_DOWN
        val song = pasted(sampleOf(pattern), hasTune = false).copy(beatsPerBar = 3)
        val section = song.chordSections.first()
        val notes = section.cues.zipWithNext { cue, next ->
            MelodyNote(section.startTick + cue.startTick, lengthTick = next.startTick - cue.startTick, midi = 60 + cue.chordIndex)
        }
        val placement = song.reopening(section).copy(bassLayerIndex = null, score = song.copy(layers = listOf(FIRST_BAR_MELODY.copy(notes = notes))))
        val progression = section.song.progression

        val linked = performChords(ChordSample.Linked(progression), pattern, MelodyInstrument.LEAD, placement = placement)

        assertEquals(section.cues, linked.cues)
        section.cues.dropLast(1).map { it.chordIndex }.distinct().forEach { index ->
            assertEquals("$index", setOf(index), placement.melodyUnder(progression.links, index, pattern)?.under?.keys)
        }
    }

    @Test
    fun `보이싱을 바꾸면 그새 찍은 멜로디 아래에 새로 놓는다`() {
        val lowMelody = MelodyNoteLayer(MelodyInstrument.LEAD, List(64) { MelodyNote(it * BEAT, BEAT, 67) })
        val triad = ChordSample.Varied(POSSIBLE_PROGRESSIONS.first(), ChordVariation())
        val song = pasted(triad, hasTune = false).let { it.copy(layers = it.layers + lowMelody) }
        val section = song.chordSections.first()

        val changed = song.redoing(section) { it.copy(variation = it.variation.copy(voicing = ChordVoicing.OPEN)) }

        assertTrue(song.notesOf(section, ChordRole.CHORDS).any { it.midi >= 67 })
        assertTrue(changed.notesOf(changed.chordSections.last(), ChordRole.CHORDS).all { it.midi < 67 })
    }

    @Test
    fun `곡에 그 화음뿐이면 치는 방식을 바꿀 때 곡의 박자도 따라가고, 다른 소리가 있으면 바꾸지 않는다`() {
        val alone = sent(sampleOf(ChordPattern.UP_AND_DOWN), hasTune = false)
        val withMelody = alone.copy(layers = alone.layers + FIRST_BAR_MELODY)

        val (aloneInWaltz, melodyInWaltz) = listOf(alone, withMelody).map { song ->
            song.redoing(song.chordSections.single()) { it.copy(variation = it.variation.copy(pattern = ChordPattern.WALTZ)) }
        }

        assertEquals(ChordPattern.WALTZ.beatsPerBar, aloneInWaltz.beatsPerBar)
        assertEquals(withMelody.beatsPerBar, melodyInWaltz.beatsPerBar)
    }

    @Test
    fun `뒤에 붙인 가락이 있어도 가락이 없는 화음에는 얹을 수 있고, 얹혀 있던 가락은 다른 멜로디를 찍은 뒤에도 고친다`() {
        val sung = pasted(sampleOf(ChordPattern.BLOCK), hasTune = true)
        val first = sung.chordSections.first()
        val unsung = sung.editingEachPart(first) { null }[first.parts.indexOfFirst { it.role == ChordRole.TUNE }]
        assertFalse(unsung.reopening(unsung.chordSections.first()).hasMelody)

        val another = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(first.startTick, BAR, 72)))
        assertFalse(sung.copy(layers = sung.layers + another).run { reopening(first) }.hasMelody)
        assertTrue(unsung.copy(layers = unsung.layers + another).run { reopening(chordSections.first()) }.hasMelody)
    }
}
