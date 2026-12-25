package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongPartKind
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Interval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SongArrangerTest {

    /** 테마의 흐름마다 하나씩, 막 고른 그대로인 토막. */
    private val themeSongs: List<ChordSample.Varied> = SongTheme.entries.flatMap { theme ->
        theme.flows.map { theme.songOver(it.progression, placement = null) }
    }

    private fun ChordSample.Varied.arranged(form: SongForm, placement: ChordPlacement? = null): ChordSample.Arranged =
        arrange(this, form, recommendContrasts(this, feeling = null), placement)

    private fun ChordSample.played(placement: ChordPlacement? = null) =
        performChords(this, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD, Random(seed = 1), placement)

    /** [section] 의 처음부터 잰, 부분마다의 음표. */
    private fun MelodyScore.notesIn(section: ChordSection): Map<ChordRole, List<MelodyNote>> = section.parts.associate { part ->
        part.role to notesOf(section, part.role).map { it.copy(startTick = it.startTick - part.startTick) }
    }

    private fun MelodyScore.sectionsOf(song: ChordSample.Arranged, kind: SongPartKind): List<ChordSection> =
        chordSections.takeLast(song.parts.size).zip(song.parts).filter { (_, part) -> part.kind == kind }.map { (section, _) -> section }

    private val ChordSample.Varied.pitchClasses: Set<Int>
        get() = played().score.layers.flatMap { (it as MelodyNoteLayer).notes }.map { it.midi % 12 }.toSet()

    @Test
    fun `어느 모양으로 펼쳐도 만든 토막은 듣던 그대로고, 되풀이할 때도 음표까지 같다`() = themeSongs.forEach { theme ->
        val alone = theme.played().score
        SongForm.entries.forEach { form ->
            val song = theme.arranged(form)
            val score = song.played().score
            val repeats = score.sectionsOf(song, SongPartKind.THEME).map { score.notesIn(it) }

            assertEquals("${theme.theme} $form", setOf(alone.notesIn(alone.chordSections.single())), repeats.toSet())
        }
    }

    @Test
    fun `우연에 맡기는 방식으로 쳐도 한 번 펼친 안에서는 만든 토막이 같은 소리로 돌아온다`() {
        listOf(ChordPattern.ALEATORIC, ChordPattern.STOCHASTIC).forEach { pattern ->
            val song = themeSongs.first().let { it.copy(variation = it.variation.copy(pattern = pattern)) }.arranged(SongForm.RONDO)
            val score = song.played().score

            assertEquals("$pattern", 1, score.sectionsOf(song, SongPartKind.THEME).map { score.notesIn(it) }.distinct().size)
        }
    }

    @Test
    fun `구간이 늘어도 레이어는 늘지 않고, 구간마다 마디를 채워 빈틈 없이 이어진다`() = themeSongs.forEach { theme ->
        SongForm.entries.forEach { form ->
            val score = theme.arranged(form).played().score
            val ends = score.chordSections.map { it.endTick }

            assertEquals("${theme.theme} $form", theme.played().score.layers.size, score.layers.size)
            assertEquals("${theme.theme} $form", listOf(0) + ends.dropLast(1), score.chordSections.map { it.startTick })
            assertTrue("${theme.theme} $form", ends.all { it % score.ticksPerBar == 0 })
        }
    }

    @Test
    fun `마디와 어긋나는 방식으로 쳐도 구간은 마디의 처음에서 시작한다`() = ChordPattern.entries.forEach { pattern ->
        val theme = themeSongs.first().let { it.copy(variation = it.variation.copy(pattern = pattern)) }
        val score = theme.arranged(SongForm.VERSE_CHORUS).played().score

        assertTrue("$pattern", score.chordSections.all { it.startTick % score.ticksPerBar == 0 })
        score.chordSections.zipWithNext { section, next ->
            assertTrue("$pattern", next.startTick - section.endTick in 0 until score.ticksPerBar)
        }
    }

    @Test
    fun `전주는 만든 토막의 처음에서, 가락이 딛는 뼈대 음만 미리 들려준다`() = themeSongs.forEach { theme ->
        val intro = theme.arranged(SongForm.VERSE_CHORUS).parts.first().song
        val chords = intro.progression.chords
        val skeleton = checkNotNull(singTune(theme, placement = null)).skeleton.map { it.midi }
        val heard = checkNotNull(singTune(intro, placement = null)).notes.map { it.midi }

        assertEquals("${theme.theme}", theme.progression.chords.take(chords.size), chords)
        assertTrue("${theme.theme}", chords.size < theme.progression.chords.size)
        assertEquals("${theme.theme}", skeleton.take(heard.size), heard)
    }

    @Test
    fun `새로 나오는 구간은 바로 앞 구간의 화음에 이어진다`() = themeSongs.forEach { theme ->
        val added = listOf(SongPartKind.CONTRAST, SongPartKind.EPISODE, SongPartKind.LIFTED_CONTRAST, SongPartKind.OUTRO)
        SongForm.entries.forEach { form ->
            theme.arranged(form).parts.zipWithNext().filter { (_, next) -> next.kind in added }.forEach { (before, next) ->
                assertEquals("${theme.theme} $form", before.song.progression.chords.last(), next.song.progression.preceding.last())
            }
        }
    }

    @Test
    fun `구간마다 제 흐름을 담아, 하나를 다시 열어 그대로 놓으면 곡도 그대로다`() = themeSongs.forEach { theme ->
        SongForm.entries.forEach { form ->
            val score = theme.arranged(form).played().score

            score.chordSections.forEach { assertEquals("${theme.theme} $form", score.inOrder, score.redoing(it).inOrder) }
        }
    }

    @Test
    fun `벗어나는 구간은 만든 토막보다 높이 부르고, 반주를 더 촘촘히나 더 세게 친다`() = themeSongs.forEach { theme ->
        val song = theme.arranged(SongForm.VERSE_CHORUS)
        val score = song.played().score
        val (home, away) = listOf(SongPartKind.THEME, SongPartKind.CONTRAST).map { score.notesIn(score.sectionsOf(song, it).first()) }
        fun Map<ChordRole, List<MelodyNote>>.height() =
            getValue(ChordRole.TUNE).let { tune -> tune.sumOf { it.midi * it.lengthTick } / tune.sumOf { it.lengthTick }.toDouble() }
        fun Map<ChordRole, List<MelodyNote>>.accompaniment() = getValue(ChordRole.CHORDS) + getValue(ChordRole.BASS)

        val (more, louder) = listOf(home, away).map { it.accompaniment() }.let { (before, after) ->
            after.size - before.size to after.maxOf { it.velocity } - before.maxOf { it.velocity }
        }

        assertTrue("${theme.theme}", away.height() > home.height())
        assertTrue("${theme.theme} $more $louder", more >= 0 && louder >= 0 && more + louder > 0)
    }

    @Test
    fun `풀리지 않은 화음으로 끝나던 곡도, 조를 올린 곡도 후주는 그 조의 으뜸화음에서 맺는다`() = themeSongs.forEach { theme ->
        SongForm.entries.forEach { form ->
            val (last, outro) = theme.arranged(form).parts.takeLast(2).map { it.song.progression }

            assertTrue("${theme.theme} $form", outro.chords.all { it.root.pitchClass == last.tonic.pitchClass })
            assertTrue("${theme.theme} $form", outro.chords.all { it.kind.tritoneCount == 0 })
        }
    }

    @Test
    fun `조를 올린 구간은 앞서 부른 가락을 반음 위로 그대로 옮긴다`() = themeSongs.forEach { theme ->
        val song = theme.arranged(SongForm.KEY_CHANGE)
        val score = song.played().score
        val (contrast, lifted) = listOf(SongPartKind.CONTRAST, SongPartKind.LIFTED_CONTRAST)
            .map { score.notesIn(score.sectionsOf(song, it).last()).getValue(ChordRole.TUNE) }

        assertEquals("${theme.theme}", contrast.map { it.copy(midi = it.midi + 1) }, lifted)
    }

    @Test
    fun `다른 장단으로 바꾼 변주는 장조를 단조로, 단조를 장조로 들려준다`() = themeSongs.forEach { theme ->
        val changed = theme.arranged(SongForm.VARIATIONS).parts.single { it.kind == SongPartKind.OTHER_MODE }.song
        val tonic = theme.progression.tonic.pitchClass
        val wasMajor = Interval.MAJOR_THIRD in theme.progression.home.scale.degrees
        val (minorThird, majorThird) = listOf(3, 4).map { (tonic + it) % 12 in changed.pitchClasses }

        assertEquals("${theme.theme}", wasMajor, minorThird)
        assertEquals("${theme.theme}", !wasMajor, majorThird)
    }

    @Test
    fun `주제와 변주는 반주를 더 세게 칠 수 없는 토막에서도 변주마다 주제와 다르게 들린다`() = ChordPattern.entries.forEach { pattern ->
        val loud = ChordVariation(pattern = pattern, dynamics = ChordDynamics.LOUD)
        val score = themeSongs.first().copy(variation = loud).arranged(SongForm.VARIATIONS).played().score
        val (theme, variations) = score.chordSections.map { score.notesIn(it) }.let { it.first() to it.drop(1) }

        assertFalse("$pattern", theme in variations)
    }

    @Test
    fun `화음이 한둘뿐인 토막도 어느 모양으로든 구간마다 소리를 내며 펼쳐진다`() = ChordPattern.entries.forEach { pattern ->
        listOf(1, 2, 3).forEach { count ->
            val short = SongTheme.RAINY_WINDOW.run { songOver(flows.first().progression.take(count), placement = null) }
            SongForm.entries.forEach { form ->
                val song = short.copy(variation = ChordVariation(pattern = pattern)).arranged(form)
                val score = song.played().score
                val heard = score.chordSections.map { score.notesIn(it).values }

                assertEquals("$pattern $count $form", song.parts.size, heard.size)
                assertTrue("$pattern $count $form", heard.flatten().all { it.isNotEmpty() })
            }
        }
    }

    @Test
    fun `이미 울리던 화음 뒤에 펼치면 전주 없이, 앞의 화음과 같은 레이어에 이어진다`() {
        val opening = paste(themeSongs.first()).performance.score
        val placement = opening.placementAt(opening.chordSections.single().endTick)
        val theme = checkNotNull(placement.continuedBy(SongTheme.RAINY_WINDOW.flows.last().progression.after(placement.preceding)))
        val song = theme.arranged(SongForm.VERSE_CHORUS, placement)

        val score = placement.place(song.played(placement)).performance.score

        assertEquals(SongPartKind.THEME, song.parts.first().kind)
        assertEquals(opening.chordSections + score.chordSections.drop(1), score.chordSections)
        assertEquals(opening.layers.size, score.layers.size)
        assertEquals(placement.startTick, score.chordSections[1].startTick)
        score.chordSections.forEach { assertEquals(score.inOrder, score.redoing(it).inOrder) }
    }

    @Test
    fun `붙여 둔 토막을 다시 열어 펼치면 그 자리부터 늘어나고, 손으로 고친 음표는 만든 토막에만 남는다`() = themeSongs.forEach { theme ->
        val pasted = paste(theme).performance.score
        val section = pasted.chordSections.single()
        ChordRole.entries.forEach { role ->
            val edited = pasted.editing(section, role) { index, note -> if (index == 0) note.copy(midi = note.midi + 1) else note }
            val placement = edited.reopening(section)
            val song = section.song.arranged(SongForm.VERSE_CHORUS, placement)

            val score = placement.place(song.played(placement)).performance.score

            val name = "${theme.theme} $role"
            assertEquals(name, song.parts.size, score.chordSections.size)
            assertEquals(name, pasted.layers.size, score.layers.size)
            val kept = edited.notesIn(section)
            score.sectionsOf(song, SongPartKind.THEME).forEach { assertEquals(name, kept, score.notesIn(it)) }
            val elsewhere = section.song.arranged(SongForm.VERSE_CHORUS).played().score
            score.sectionsOf(song, SongPartKind.CONTRAST).zip(elsewhere.sectionsOf(song, SongPartKind.CONTRAST)) { one, other ->
                assertEquals(name, elsewhere.notesIn(other), score.notesIn(one))
            }
        }
    }

    @Test
    fun `뒤에 다른 화음이나 멜로디가 있을 때만 펼칠 자리가 없다`() {
        val song = paste(themeSongs.first()).performance.score
        val section = song.chordSections.single()
        val drums = MelodyNoteLayer(MelodyInstrument.DRUMS, listOf(MelodyNote(section.endTick, BEAT, 36)))

        assertTrue(song.copy(layers = song.layers + drums).placementAt(section.endTick).hasRoom)
        assertTrue(song.reopening(section).hasRoom)
        assertFalse(song.placementAt(section.endTick - song.ticksPerBar).hasRoom)
        assertFalse(songAbove(lowest = 72).placementAt(0).hasRoom)
        assertNotEquals(0, section.endTick)
    }
}
