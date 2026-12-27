package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.NoteVariation
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.VariedNotes
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NoteVaryerTest {

    /** [score] 의 [layerIndex] 번 레이어에서 [indices] 를 골라 바꿔 본 것. */
    private class Case(val name: String, val score: MelodyScore, val layerIndex: Int, val indices: Set<Int>) {
        val notes: List<MelodyNote> = score.notesOf(layerIndex)
        val picked: List<MelodyNote> = notes.filterIndexed { index, _ -> index in indices }
        val kept: List<MelodyNote> = notes.filterIndexed { index, _ -> index !in indices }
        val harmonies: List<Harmony> = score.harmoniesUntil(notes.maxOf { it.endTick })
        val variations: Map<NoteVariation, VariedNotes> = score.variationsOf(layerIndex, indices)

        /** 바꾼 음표를 시작하는 차례로. */
        fun variedBy(variation: NoteVariation): List<MelodyNote>? = variations[variation]?.let { varied ->
            varied.indices.map(varied.score.notesOf(layerIndex)::get).sortedBy { it.startTick }
        }

        fun harmonyAt(tick: Int): Harmony = harmonies.last { it.ticks.first <= tick }
    }

    /** 조가 바뀌고 장단이 다른 화음이 섞이도록 테마마다 펼친 곡. */
    private val songs: Map<SongTheme, MelodyScore> = SongTheme.entries.associateWith { theme ->
        val song = theme.songOver(theme.flows.first().progression, placement = null)
        performChords(
            arrange(song, SongForm.KEY_CHANGE, recommendContrasts(song, feeling = null), placement = null),
            ChordPattern.BLOCK, MelodyInstrument.LEAD, Random(seed = 1),
        ).score
    }

    /** 레이어마다 통째로 고른 것. */
    private val wholeLayers: List<Case> = songs.flatMap { (theme, score) ->
        score.layers.indices.map { Case("$theme $it", score, it, score.notesOf(it).indices.toSet()) }
    }

    /** 레이어마다 듬성듬성 고른 것. */
    private val scattered: List<Case> = wholeLayers.map { case ->
        val random = Random(seed = 1)
        Case("${case.name} 일부", case.score, case.layerIndex, case.indices.filter { random.nextInt(3) > 0 }.toSet())
    }

    private fun Case.forEachVaried(check: (name: String, varied: List<MelodyNote>) -> Unit) =
        variations.keys.forEach { check("$name $it", checkNotNull(variedBy(it))) }

    /** 화음을 붙이지 않고 직접 찍은 멜로디. */
    private fun drawn(vararg notes: Pair<Int, Int>, instrument: MelodyInstrument = MelodyInstrument.LEAD): Case {
        val starts = notes.runningFold(0) { start, (_, beats) -> start + beats * BEAT }
        return drawn(instrument, notes.zip(starts) { (key, beats), start -> MelodyNote(start, beats * BEAT, key) })
    }

    private fun drawn(instrument: MelodyInstrument, notes: List<MelodyNote>) =
        Case("직접 찍은 것", MelodyScore(layers = listOf(MelodyNoteLayer(instrument, notes))), layerIndex = 0, notes.indices.toSet())

    /** 도도솔솔 라라솔 파파미미 레레도. */
    private val star = drawn(
        60 to 1, 60 to 1, 67 to 1, 67 to 1, 69 to 1, 69 to 1, 67 to 2, 65 to 1, 65 to 1, 64 to 1, 64 to 1, 62 to 1, 62 to 1, 60 to 2,
    )

    /** 다장조 음계를 오르내리다 음계 밖의 시♭ 까지 내려간다. */
    private val chromatic = drawn(60 to 1, 62 to 1, 64 to 1, 65 to 1, 67 to 1, 69 to 1, 71 to 2, 72 to 1, 58 to 1, 60 to 2)

    /** 두 박마다 네 음을 함께 누른 것. */
    private val chords = drawn(
        MelodyInstrument.LEAD,
        (0..3).flatMap { index -> listOf(48, 60, 64, 67).map { MelodyNote(2 * index * BEAT, 2 * BEAT - RELEASE, it + index) } },
    )

    /** 화음 하나가 두 마디를 쓰는, 일곱으로 세는 곡에서 마디 하나씩만 고른 것. */
    private val barsOfSeven: List<Case> = MelodyScore(beatsPerBar = 7).atStart().let { placement ->
        val song = SongTheme.RAINY_WINDOW.run { songOver(flows.first().progression, placement) }
        val score = performChords(song, ChordPattern.BLOCK, MelodyInstrument.LEAD, placement = placement).score
        score.layers.indices.flatMap { layer ->
            val bars = score.notesOf(layer).withIndex().groupBy({ it.value.startTick / score.ticksPerBar }, { it.index })
            bars.map { (bar, indices) -> Case("7박 $layer ${bar}마디", score, layer, indices.toSet()) }
        }
    }

    private val every: List<Case> = wholeLayers + scattered + barsOfSeven + star + chromatic + chords

    private fun List<MelodyNote>.keysInBars(): List<List<Int>> = groupBy { it.startTick / BAR }.values.map { it.keys }

    @Test
    fun `고르지 않은 음표와 다른 레이어, 붙인 화음의 흐름은 그대로다`() = scattered.forEach { case ->
        case.variations.forEach { (variation, varied) ->
            val name = "${case.name} $variation"
            val notes = varied.score.notesOf(case.layerIndex)
            assertEquals(name, case.kept, notes.filterIndexed { index, _ -> index !in varied.indices })
            assertEquals(name, case.score.copy(layers = emptyList()), varied.score.copy(layers = emptyList()))
            val others = case.score.layers.indices - case.layerIndex
            assertEquals(name, others.map(case.score.layers::get), others.map(varied.score.layers::get))
        }
    }

    @Test
    fun `바꾼 음표는 고른 박 안에 있고, 같은 건반을 겹쳐 누르지 않는다`() = every.forEach { case ->
        val start = case.score.gridCellAt(case.picked.minOf { it.startTick }, BEAT).first
        val end = case.score.gridCellAt(case.picked.maxOf { it.endTick } - 1, BEAT).last + 1
        case.forEachVaried { name, varied ->
            assertTrue(name, varied.all { it.startTick >= start && it.endTick <= end && it.lengthTick > 0 })
            assertTrue(name, varied.all { it.midi in MelodyNote.PITCH_RANGE })
            (case.kept.filter { kept -> varied.any { it.midi == kept.midi } } + varied).groupBy { it.midi }.values.forEach { same ->
                same.sortedBy { it.startTick }.zipWithNext { note, next ->
                    assertTrue(name, note.endTick <= next.startTick || (note in case.kept && next in case.kept))
                }
            }
        }
    }

    @Test
    fun `새로 생긴 음은 찍을 수 있는 가장 잘은 간격보다 촘촘하지 않다`() = every.forEach { case ->
        val before = case.picked.map { it.startTick }.toSet()
        case.forEachVaried { name, varied ->
            varied.map { it.startTick }.distinct().zipWithNext { one, next ->
                assertTrue(name, next - one >= SIXTEENTH || (one in before && next in before))
            }
        }
    }

    @Test
    fun `바꿔도 그대로인 변주는 권하지 않고, 엇박의 음 하나도 사라지게 하지 않는다`() {
        val offBeat = drawn(MelodyInstrument.LEAD, listOf(MelodyNote(EIGHTH, EIGHTH, 60)))
        (every + offBeat).forEach { case ->
            case.forEachVaried { name, varied ->
                assertTrue(name, varied.isNotEmpty())
                assertFalse(name, varied.toSet() == case.picked.toSet())
            }
        }
        listOf(NoteVariation.TOP_ONLY, NoteVariation.LEGATO).forEach { assertFalse("$it", it in star.variations) }
    }

    @Test
    fun `때를 옮겨도 음이 하나도 남지 않는 화음은 없고, 그 화음 위에서 부르던 음이거나 그 화음의 음이다`() = wholeLayers.forEach { case ->
        val moving = listOf(NoteVariation.RETROGRADE, NoteVariation.DIMINUTION, NoteVariation.AUGMENTATION, NoteVariation.THINNED)
        moving.forEach { variation ->
            val varied = case.variedBy(variation) ?: return@forEach
            val before = case.picked.groupBy { case.harmonyAt(it.startTick) }
            val after = varied.groupBy { case.harmonyAt(it.startTick) }

            assertEquals("${case.name} $variation", before.keys, after.keys)
            after.forEach { (harmony, notes) ->
                val allowed = before.getValue(harmony).pitchClasses + harmony.tones.orEmpty()
                assertTrue("${case.name} $variation", allowed.containsAll(notes.pitchClasses))
            }
        }
    }

    @Test
    fun `뒤집거나 옮겨 센박에 새로 온 음은 그때 울리는 화음의 음이다`() = wholeLayers.forEach { case ->
        listOf(NoteVariation.INVERSION, NoteVariation.RETROGRADE, NoteVariation.AUGMENTATION).forEach { variation ->
            val arrived = case.variedBy(variation).orEmpty().filter { note ->
                note.startTick % case.score.ticksPerBar == 0 && case.picked.none { it.startTick == note.startTick && it.midi == note.midi }
            }
            arrived.forEach { assertTrue("${case.name} $variation", it.midi % 12 in case.harmonyAt(it.startTick).tones.orEmpty()) }
        }
    }

    @Test
    fun `위아래를 뒤집으면 머물던 높이 안에서 오르내림이 반대가 되고, 한 번 더 뒤집으면 돌아온다`() {
        val keys = star.picked.keys
        val turned = checkNotNull(star.variedBy(NoteVariation.INVERSION))
        fun List<Int>.directions() = zipWithNext { one, next -> next.compareTo(one) }

        assertEquals(keys.directions().map { -it }, turned.keys.directions())
        assertEquals(keys.min() to keys.max(), turned.keys.min() to turned.keys.max())
        assertEquals(star.picked.map { it.startTick to it.lengthTick }, turned.map { it.startTick to it.lengthTick })
        assertEquals(star.picked, drawn(MelodyInstrument.LEAD, turned).variedBy(NoteVariation.INVERSION))
        chromatic.picked.zip(checkNotNull(chromatic.variedBy(NoteVariation.INVERSION))) { note, varied ->
            if (note.midi % 12 in C_MAJOR_SCALE) assertTrue(varied.midi % 12 in C_MAJOR_SCALE)
        }
    }

    @Test
    fun `건반 사이의 음도 변주에 따라 함께 뒤집히고, 꾸미면 부르던 음만 벗어난 채로 남는다`() {
        val between = drawn(MelodyInstrument.LEAD, star.picked.mapIndexed { index, note -> note.copy(cents = index % 2 * 50) })
        val turned = checkNotNull(between.variedBy(NoteVariation.INVERSION))
        val ornamented = checkNotNull(between.variedBy(NoteVariation.ORNAMENTED))
        fun List<MelodyNote>.steps() = zipWithNext { one, next -> next.pitch.compareTo(one.pitch) }

        assertEquals(between.picked.steps().map { -it }, turned.steps())
        ornamented.forEach { note ->
            val sung = between.picked.last { it.startTick <= note.startTick }
            assertEquals("$note", if (note.midi == sung.midi) sung.cents else 0, note.cents)
        }
    }

    @Test
    fun `앞뒤를 뒤집으면 마디마다 차례와 길이가 거꾸로고, 끊어 친 음도 박에서 밀리지 않는다`() {
        val turned = checkNotNull(star.variedBy(NoteVariation.RETROGRADE))
        val staccato = drawn(MelodyInstrument.LEAD, star.picked.map { it.copy(lengthTick = EIGHTH) }).variedBy(NoteVariation.RETROGRADE)

        assertEquals(star.picked.keysInBars().map { it.reversed() }, turned.keysInBars())
        assertEquals(star.picked.keysInBars(), drawn(MelodyInstrument.LEAD, turned).variedBy(NoteVariation.RETROGRADE)?.keysInBars())
        assertEquals(turned.keysInBars(), staccato?.keysInBars())
        assertTrue(checkNotNull(staccato).all { it.startTick % BEAT == 0 })
    }

    @Test
    fun `두 배 빠르면 절반 길이로 두 번, 두 배 느리면 앞 절반만 두 배로 끈다`() {
        val faster = checkNotNull(star.variedBy(NoteVariation.DIMINUTION))
        val slower = checkNotNull(star.variedBy(NoteVariation.AUGMENTATION))

        assertEquals(star.picked.keysInBars().map { it + it }, faster.keysInBars())
        assertEquals(star.picked.sumOf { it.lengthTick }, faster.sumOf { it.lengthTick })
        assertEquals(star.picked.keysInBars().map { it.take(2) }, slower.keysInBars())
        assertTrue(slower.all { it.lengthTick == 2 * BEAT })
    }

    @Test
    fun `꾸미면 부르던 음은 제자리에서 시작하고, 사이에 음계의 음이 는다`() = (wholeLayers + star).forEach { case ->
        val varied = case.variedBy(NoteVariation.ORNAMENTED) ?: return@forEach
        val places = varied.map { it.startTick to it.midi }
        val added = varied.filter { note -> case.picked.none { it.startTick == note.startTick } }

        assertTrue(case.name, places.containsAll(case.picked.map { it.startTick to it.midi }))
        assertTrue(case.name, added.isNotEmpty())
        added.forEach { note ->
            val sounding = case.picked.last { it.startTick < note.startTick }.midi
            assertTrue(case.name, note.midi % 12 in case.harmonyAt(note.startTick).scale || note.midi == sounding)
            if (case === star) assertTrue(note.midi % 12 in C_MAJOR_SCALE)
        }
    }

    @Test
    fun `함께 누른 음은 맨 윗소리만 꾸민다`() {
        val ornamented = checkNotNull(chords.variedBy(NoteVariation.ORNAMENTED))
        val lower = chords.picked.groupBy { it.startTick }.values.flatMap { chord -> chord - chord.maxBy { it.midi } }

        assertTrue(ornamented.containsAll(lower))
    }

    @Test
    fun `짧게 끊거나 길게 이어도 치는 때와 음은 그대로고, 이은 음은 다음 음이나 다음 화음 앞에서 그친다`() = every.forEach { case ->
        val before = case.picked.associateBy { it.startTick to it.midi }
        val (short, long) = listOf(NoteVariation.STACCATO, NoteVariation.LEGATO).map { variation ->
            case.variedBy(variation).orEmpty().associateBy { it.startTick to it.midi }.ifEmpty { before }
        }
        assertEquals(case.name, before.keys, short.keys)
        assertEquals(case.name, before.keys, long.keys)
        short.forEach { (place, note) -> assertTrue(case.name, note.lengthTick <= before.getValue(place).lengthTick) }
        long.filter { (place, note) -> note != before[place] }.values.forEach { note ->
            assertTrue(case.name, note.endTick <= case.harmonyAt(note.startTick).endTick)
            assertTrue(case.name, case.picked.none { it.startTick > note.startTick && it.startTick < note.endTick })
            // 같은 건반은 떼었다가 다시 눌러야 새로 친 것으로 들린다.
            assertTrue(case.name, case.picked.none { it.midi == note.midi && it.startTick == note.endTick })
        }
    }

    @Test
    fun `솎아내면 센 자리의 음만 제자리에 남아 덜어 낸 음의 끝까지 울린다`() {
        val halfBars = listOf(60, 67, 69, 67, 65, 64, 62, 60).mapIndexed { index, key -> MelodyNote(index * 2 * BEAT, 2 * BEAT, key) }

        assertEquals(halfBars, star.variedBy(NoteVariation.THINNED))
        wholeLayers.forEach { case ->
            val varied = case.variedBy(NoteVariation.THINNED) ?: return@forEach
            assertTrue(case.name, varied.size < case.picked.size)
            assertTrue(case.name, case.picked.map { it.startTick to it.midi }.containsAll(varied.map { it.startTick to it.midi }))
        }
    }

    @Test
    fun `화음에 맞추면 센박의 음은 모두 화음의 음이고, 화음을 붙이지 않은 데서는 권하지 않는다`() {
        wholeLayers.forEach { case ->
            val fitted = case.variedBy(NoteVariation.FITTED_TO_CHORDS) ?: return@forEach
            fitted.filter { it.startTick % case.score.ticksPerBar == 0 }.forEach {
                assertTrue(case.name, it.midi % 12 in case.harmonyAt(it.startTick).tones.orEmpty())
            }
        }
        assertTrue(wholeLayers.any { NoteVariation.FITTED_TO_CHORDS in it.variations })
        assertFalse(NoteVariation.FITTED_TO_CHORDS in chromatic.variations)
    }

    @Test
    fun `화음에 맞추면 건반 사이의 음도 건반에 앉는다`() {
        val song = SongTheme.RAINY_WINDOW.run { songOver(flows.first().progression, placement = null) }
            .copy(variation = ChordVariation(pattern = ChordPattern.QUARTER_TONES))
        val score = performChords(song, ChordPattern.BLOCK, MelodyInstrument.LEAD).score
        val case = Case("사분음", score, layerIndex = 0, score.notesOf(0).indices.toSet())

        assertTrue(case.picked.any { it.cents != 0 })
        assertTrue(checkNotNull(case.variedBy(NoteVariation.FITTED_TO_CHORDS)).all { it.cents == 0 })
    }

    @Test
    fun `옥타브는 음 하나라도 건반을 벗어나면 권하지 않는다`() {
        val high = drawn(72 to 1, MelodyNote.PITCH_RANGE.last to 1)

        assertFalse(NoteVariation.OCTAVE_UP in high.variations)
        assertEquals(high.picked.map { it.copy(midi = it.midi - 12) }, high.variedBy(NoteVariation.OCTAVE_DOWN))
    }

    @Test
    fun `맨 윗소리와 맨 아랫소리는 함께 누른 음 가운데 하나씩만 남긴다`() {
        assertEquals(listOf(67, 68, 69, 70), chords.variedBy(NoteVariation.TOP_ONLY)?.keys)
        assertEquals(listOf(48, 49, 50, 51), chords.variedBy(NoteVariation.BOTTOM_ONLY)?.keys)
    }

    @Test
    fun `드럼은 줄을 바꾸지 않고 때만 옮긴다`() {
        val drums = drawn(36 to 1, 38 to 1, 42 to 1, 42 to 1, 36 to 2, 38 to 1, instrument = MelodyInstrument.DRUMS)

        assertTrue(NoteVariation.RETROGRADE in drums.variations)
        drums.forEachVaried { name, varied -> assertTrue(name, varied.all { it.midi in drums.picked.keys }) }
        assertFalse(NoteVariation.OCTAVE_DOWN in drums.variations)
    }

    @Test
    fun `붙인 화음이 마디 가운데에서 끝난 뒤에 직접 찍은 음표도 제자리에서 바뀐다`() {
        val song = SongTheme.RAINY_WINDOW.run { songOver(flows.first().progression.take(1), placement = null) }
            .copy(variation = ChordVariation(pattern = ChordPattern.ADDITIVE_PROCESS))
        val score = performChords(song, ChordPattern.BLOCK, MelodyInstrument.LEAD).score
        val section = score.chordSections.single()
        val after = List(4) { MelodyNote(section.endTick + it * EIGHTH, EIGHTH, 72 + it) }
        val longer = score.copy(layers = score.layers + MelodyNoteLayer(MelodyInstrument.LEAD, after))
        val case = Case("뒤에 찍은 것", longer, score.layers.size, after.indices.toSet())

        assertTrue(section.endTick % score.ticksPerBar != 0)
        assertEquals(after.keys.reversed(), case.variedBy(NoteVariation.RETROGRADE)?.keys)
    }

    private companion object {
        val C_MAJOR_SCALE = setOf(0, 2, 4, 5, 7, 9, 11)

        fun MelodyScore.notesOf(layerIndex: Int): List<MelodyNote> = (layers[layerIndex] as MelodyNoteLayer).notes
    }
}

private val List<MelodyNote>.pitchClasses: Set<Int> get() = map { it.midi % 12 }.toSet()
