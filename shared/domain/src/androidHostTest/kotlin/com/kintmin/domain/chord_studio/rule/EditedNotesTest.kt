package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordCue
import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPart
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSection
import com.kintmin.domain.chord_studio.model.ChordSetting
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.EditedNotes
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 붙인 뒤에 손으로 고친 음표가 화음을 다시 고칠 때 어떻게 되는가. */
class EditedNotesTest {

    private val accompaniment = listOf(ChordRole.CHORDS, ChordRole.BASS)

    private val cMajor = chordOf(PitchLetter.C, ChordKind.MAJOR)
    private val fourChords = ChordSample.Varied(
        progressionOf(listOf(cMajor, chordOf(PitchLetter.A, ChordKind.MINOR), chordOf(PitchLetter.F, ChordKind.MAJOR), cMajor)),
        ChordVariation(),
    )

    private fun chordOf(root: PitchLetter, kind: ChordKind) = Chord(PitchName(root), kind)

    /** 3도와 5도가 있는 화음들을 열두 음 위에 놓은 것. */
    private val others: List<Chord> = PitchName.COMMON.flatMap { root ->
        listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.MAJOR_7, ChordKind.MINOR_7, ChordKind.DOMINANT_7).map { Chord(root, it) }
    }

    private fun changing(change: ChordProgression.() -> ChordProgression?): (ChordSample.Varied) -> ChordSample.Varied =
        { it.copy(progression = it.progression.change() ?: it.progression) }

    private fun replacing(index: Int, chord: Chord) = changing { replacing(index, chord) }

    /** 치는 방식과 보이싱, 가락은 그대로 두고 고치는 여러 가지. */
    private val changes: Map<String, (ChordSample.Varied) -> ChordSample.Varied> = mapOf(
        "바꾸기" to changing { replacing(2, chords[4]) },
        "끼우기" to changing { splitting(4)?.replacing(5, chords[0]) },
        "빼기" to changing { removing(1) },
        "옮기기" to changing { moving(2, 0) },
        "줄이기" to changing { lengthening(2, halves = -1, keepsRest = true) },
        "뒤로 늘리기" to changing { lengthening(links.lastIndex, halves = 1, keepsRest = true) },
        "시작음" to changing { startingOn(PitchName(PitchLetter.F)) },
        "여리게" to { it.copy(variation = it.variation.copy(dynamics = ChordDynamics.SOFT)) },
        "세게" to { it.copy(variation = it.variation.copy(dynamics = ChordDynamics.LOUD)) },
        "화음 변주" to { it.copy(variation = it.variation + ChordSubstitution.EXTENSION) },
    )

    private fun MelodyScore.editing(roles: List<ChordRole>, change: (Int, MelodyNote) -> MelodyNote?): MelodyScore =
        chordSections.last().let { section -> roles.fold(this) { score, role -> score.editing(section, role, change) } }

    /** 마지막에 붙인 화음의 부분마다 음표를 지우고, 밀고, 높이와 길이를 바꾼 곡. 화음의 음을 모두 지우지는 않는다. */
    private fun MelodyScore.touchedUp(): MelodyScore {
        val section = chordSections.last()
        fun chordAt(note: MelodyNote) = section.cues.indexOfLast { section.startTick + it.startTick <= note.startTick }
        return section.parts.fold(this) { score, (role) ->
            val counts = score.notesOf(section, role).groupingBy(::chordAt).eachCount()
            score.editing(section, role) { index, note ->
                when (index % 5) {
                    1 -> note.takeIf { counts[chordAt(it)] == 1 }
                    2 -> note.copy(startTick = note.startTick + note.lengthTick / 2, lengthTick = note.lengthTick / 2)
                    3 -> note.copy(midi = note.midi + 1)
                    4 -> note.copy(lengthTick = note.lengthTick * 3)
                    else -> note
                }
            }
        }
    }

    /** 음은 그대로 두고 리듬만 바꾼 곡. */
    private fun MelodyScore.shortened(): MelodyScore =
        editing(chordSections.last().parts.map { it.role }) { _, note -> note.copy(lengthTick = note.lengthTick / 2) }

    private fun MelodyScore.redoingLast(change: (ChordSample.Varied) -> ChordSample.Varied = { it }): MelodyScore =
        redoing(chordSections.last(), change = change)

    /** 마지막에 붙인 화음의 [role] 이 [index] 번째 화음 동안 치는 음표. 시작은 그 화음이 시작하는 때부터 잰다. */
    private fun MelodyScore.notesAt(index: Int, role: ChordRole): List<MelodyNote> {
        val section = chordSections.last()
        val from = section.cues.first { it.chordIndex == index }.startTick
        val until = section.cues.firstOrNull { it.startTick > from }?.startTick ?: section.lengthTick
        return notesOf(section, role).map { it.copy(startTick = it.startTick - section.startTick) }
            .filter { it.startTick in from until until }.map { it.copy(startTick = it.startTick - from) }
    }

    /** 마지막에 붙인 화음의 [role] 이 치는 음표. */
    private fun MelodyScore.lastNotesOf(role: ChordRole): List<MelodyNote> = notesOf(chordSections.last(), role)

    private fun MelodyScore.pastingFourChords(): MelodyScore = atStart().run {
        place(performChords(fourChords, ChordPattern.BLOCK, MelodyInstrument.LEAD, placement = this)).performance.score
    }

    /** 2.3.0 이 C, F, G 를 붙인 그대로. 두 칸짜리 F 를 칸마다 따로 놓고 두 번 쳤다. */
    private val pastedBy230: MelodyScore = run {
        fun strikes(vararg chords: List<Int>) =
            chords.flatMapIndexed { index, keys -> keys.map { MelodyNote(index * 2 * BEAT, 2 * BEAT - RELEASE, it, STRONG) } }
        val progression = progressionOf(listOf(PitchLetter.C, PitchLetter.F, PitchLetter.G).map { chordOf(it, ChordKind.MAJOR) })
            .run { copy(links = links.mapIndexed { index, link -> if (index == 1) link.copy(halves = 4) else link }) }
        MelodyScore(
            layers = listOf(
                MelodyNoteLayer(
                    MelodyInstrument.LEAD,
                    strikes(listOf(55, 60, 64, 67), listOf(57, 60, 65, 72), listOf(57, 60, 65, 77), listOf(59, 62, 67, 74)),
                ),
                MelodyNoteLayer(MelodyInstrument.BASS, strikes(listOf(48), listOf(41), listOf(41), listOf(43))),
            ),
            chordSections = listOf(
                ChordSection(
                    song = ChordSample.Varied(progression, ChordVariation()),
                    setting = ChordSetting(beatsPerBar = 4, holdTick = 2 * BEAT, melodyBottom = null),
                    cues = listOf(ChordCue(0, 0), ChordCue(2 * BEAT, 1), ChordCue(4 * BEAT, 1), ChordCue(6 * BEAT, 2)),
                    lengthTick = 8 * BEAT,
                    parts = listOf(ChordRole.CHORDS, ChordRole.BASS).mapIndexed { index, role -> ChordPart(role, index, startTick = 0) },
                ),
            ),
        )
    }

    @Test
    fun `배포된 앱이 칸마다 다시 친 긴 화음은 손으로 고친 것이 아니고, 다른 화음을 바꾸면 한 번 울려 이어진다`() {
        assertEquals(setOf(emptyList<EditedNotes>()), pastedBy230.reopening(pastedBy230.chordSections.single()).edits.values.toSet())

        val changed = pastedBy230.redoingLast(replacing(2, chordOf(PitchLetter.A, ChordKind.MINOR)))
        accompaniment.forEach { role ->
            val long = changed.lastNotesOf(role).filter { it.startTick in 2 * BEAT until 6 * BEAT }

            assertEquals("$role", setOf(2 * BEAT to 4 * BEAT - RELEASE), long.map { it.startTick to it.lengthTick }.toSet())
        }
    }

    @Test
    fun `배포된 앱이 붙인 뒤에 손으로 고친 음표는 그대로 지킨다`() {
        val edited = pastedBy230.editing(listOf(ChordRole.CHORDS)) { index, note -> if (index == 0) note.copy(midi = note.midi + 1) else note }
        val changed = edited.redoingLast(replacing(2, chordOf(PitchLetter.A, ChordKind.MINOR)))

        assertNotEquals(pastedBy230.notesAt(0, ChordRole.CHORDS), edited.notesAt(0, ChordRole.CHORDS))
        assertEquals(edited.notesAt(0, ChordRole.CHORDS), changed.notesAt(0, ChordRole.CHORDS))
    }

    private val MelodyScore.lastChordStart: Int get() = chordSections.last().run { startTick + cues.last().startTick }

    private val List<MelodyNote>.pitchClasses: Set<Int> get() = map { it.midi % 12 }.toSet()

    @Test
    fun `화음을 어떻게 몇 번을 고쳤든, 되돌리면 손으로 고친 그대로다`() = ChordPattern.entries.forEach { pattern ->
        val song = pasted(sampleOf(pattern), hasTune = true).touchedUp()
        val original = song.chordSections.last().song

        changes.forEach { (name, change) ->
            assertNotEquals(name, original, change(original))
            assertEquals("$pattern $name", song.inOrder, song.redoingLast(change).redoingLast { original }.inOrder)
        }
        val changedByAll = changes.values.fold(song) { score, change -> score.redoingLast(change) }
        assertEquals("$pattern", song.inOrder, changedByAll.redoingLast { original }.inOrder)
    }

    @Test
    fun `화음을 바꾼 뒤에 다른 데를 더 고치고 되돌려도, 저마다 마지막으로 고친 그대로다`() = FAITHFUL_PATTERNS.forEach { pattern ->
        val song = pasted(sampleOf(pattern), hasTune = true).touchedUp()
        val section = song.chordSections.last()
        val changed = song.redoingLast(changes.getValue("바꾸기"))
        val lastChordStart = song.lastChordStart
        val editedAgain = changed.editing(section.parts.map { it.role }) { _, note ->
            if (note.startTick < lastChordStart) note else note.copy(midi = note.midi - 1)
        }

        assertEquals("$pattern", editedAgain.inOrder, editedAgain.redoingLast().inOrder)
        val back = editedAgain.redoingLast { section.song }
        section.parts.forEach { (role) ->
            val (early, late) = back.lastNotesOf(role).partition { it.startTick < lastChordStart }
            assertEquals("$pattern $role", song.notesOf(section, role).filter { it.startTick < lastChordStart }, early)
            assertEquals("$pattern $role", editedAgain.notesOf(section, role).filter { it.startTick >= lastChordStart }, late)
        }
    }

    @Test
    fun `첫 화음의 음표를 지우고 곡의 맨 앞으로 끌어 흐름이 곡보다 먼저 시작해도, 되돌리면 고친 그대로다`() {
        val song = MelodyScore().pastingFourChords().shortened()
            .editing(accompaniment) { _, note -> note.takeIf { it.startTick >= BAR } }
            .editing(accompaniment) { _, note -> note.copy(startTick = note.startTick - BAR) }

        assertTrue(song.chordSections.single().startTick < 0)
        assertEquals(song.inOrder, song.redoingLast(replacing(1, others.first())).redoingLast { fourChords }.inOrder)
    }

    @Test
    fun `화음을 바꾸면 고친 음표는 리듬과 높낮이의 차례를 지키며 새 화음의 음으로 옮겨 가고, 다른 화음의 음표는 그대로다`() {
        val song = pasted(fourChords.copy(variation = ChordVariation(pattern = ChordPattern.UP_AND_DOWN)), hasTune = true).shortened()
        val before = song.chordSections.last()
        val oldTones = fourChords.progression.chords[1].pitchClasses

        others.forEach { chord ->
            val changed = song.redoingLast(replacing(1, chord))
            before.parts.forEach { (role) ->
                val (old, new) = listOf(song, changed).map { it.notesAt(1, role) }
                assertEquals("$chord $role", old.map { it.startTick to it.lengthTick }, new.map { it.startTick to it.lengthTick })
                old.zip(new).forEach { (note, moved) ->
                    assertTrue("$chord $role $note $moved", note.midi % 12 !in oldTones || moved.midi % 12 in chord.pitchClasses)
                    old.zip(new).forEach { (other, movedOther) ->
                        assertTrue("$chord $role", note.midi >= other.midi || moved.midi <= movedOther.midi)
                    }
                }
                listOf(0, 2, 3).forEach { assertEquals("$chord $role $it", song.notesAt(it, role), changed.notesAt(it, role)) }
            }
        }
    }

    @Test
    fun `색만 바꾼 화음도 반주를 고친 데에서 달라진 음이 들린다`() = FAITHFUL_PATTERNS.forEach { pattern ->
        val song = pasted(fourChords.copy(variation = ChordVariation(pattern = pattern)), hasTune = false).shortened()

        listOf(ChordKind.MINOR, ChordKind.MAJOR_7, ChordKind.DOMINANT_7, ChordKind.SUS_4).map { Chord(cMajor.root, it) }.forEach { chord ->
            val heard = song.redoingLast(replacing(3, chord)).notesAt(3, ChordRole.CHORDS).pitchClasses
            assertTrue("$pattern $chord $heard", heard.containsAll(chord.pitchClasses - cMajor.pitchClasses))
        }
    }

    @Test
    fun `3도를 덜어 내고 근음과 5도만 남긴 반주는 어떤 화음으로 바꿔도 근음과 5도만 친다`() = FAITHFUL_PATTERNS.forEach { pattern ->
        val song = pasted(fourChords.copy(variation = ChordVariation(pattern = pattern)), hasTune = false)
            .editing(listOf(ChordRole.CHORDS)) { _, note -> note.takeIf { it.midi % 12 in setOf(0, 7) } }

        others.forEach { chord ->
            val heard = song.redoingLast(replacing(3, chord)).notesAt(3, ChordRole.CHORDS).pitchClasses
            assertEquals("$pattern $chord", setOf(0, 7).map { (chord.root.pitchClass + it) % 12 }.toSet(), heard)
        }
    }

    @Test
    fun `앱이 치는 베이스가 화음을 따라 옮겨 가면 고친 베이스도 함께 가고, 지속저음은 머문다`() {
        fun bassAfter(pattern: ChordPattern, chord: Chord): Pair<List<Int>, List<Int>> {
            val plain = pasted(fourChords.copy(variation = ChordVariation(pattern = pattern)), hasTune = false)
            return listOf(plain, plain.shortened()).map { it.redoingLast(replacing(1, chord)).notesAt(1, ChordRole.BASS).keys }
                .let { (played, edited) -> played to edited }
        }
        others.forEach { chord ->
            listOf(ChordPattern.BLOCK, ChordPattern.UP_AND_DOWN, ChordPattern.PEDAL_POINT).forEach { pattern ->
                val (played, edited) = bassAfter(pattern, chord)
                assertEquals("$pattern $chord", played, edited)
            }
        }
    }

    @Test
    fun `화음을 끼우고 빼고 옮겨도 고친 반주에 빈 데가 생기지 않는다`() {
        val sample = sampleOf(ChordPattern.BLOCK)
        val song = pasted(sample, hasTune = false).editing(accompaniment) { _, note -> note.copy(midi = note.midi + 1) }

        changes.forEach { (name, change) ->
            val changed = song.redoingLast(change)
            val section = changed.chordSections.last()
            accompaniment.forEach { role ->
                val end = changed.notesOf(section, role).fold(section.startTick) { heardUntil, note ->
                    assertTrue("$name $role $note", note.startTick <= heardUntil + RELEASE)
                    maxOf(heardUntil, note.endTick)
                }
                assertTrue("$name $role", end >= section.endTick - RELEASE)
            }
        }
    }

    @Test
    fun `화음을 둘로 나누기만 하면 고친 음표는 끊기지 않고 고친 그대로다`() {
        val song = pasted(fourChords, hasTune = false).editing(accompaniment) { _, note -> note.copy(midi = note.midi + 12) }

        val changed = song.redoingLast(changing { splitting(1) })

        accompaniment.forEach { assertEquals("$it", song.lastNotesOf(it), changed.lastNotesOf(it)) }
    }

    @Test
    fun `한 마디를 나눠 쓰던 두 화음에서 하나만 고치고 하나를 빼면, 고친 데에는 고친 음표만 울리고 나머지에는 빈 데가 없다`() {
        val plain = pasted(changing { splitting(1)?.replacing(2, others.first()) }(fourChords), hasTune = false)
        val section = plain.chordSections.last()
        val (start, middle, end) = section.cues.slice(1..3).map { section.startTick + it.startTick }
        val halves = listOf(start until middle, middle until end)

        listOf(halves, halves.reversed()).forEach { (edited, rest) ->
            val song = plain.editing(accompaniment) { _, note -> if (note.startTick in edited) note.copy(lengthTick = EIGHTH) else note }
            val changed = song.redoingLast(changing { removing(2) })
            accompaniment.forEach { role ->
                val (old, new) = listOf(song, changed).map { score ->
                    score.lastNotesOf(role).filter { it.startTick <= edited.last && it.endTick > edited.first }
                }
                assertEquals("$edited $role", old.map { it.startTick to it.lengthTick }, new.map { it.startTick to it.lengthTick })
                val played = changed.lastNotesOf(role).filter { it.startTick in rest }
                assertEquals("$edited $role", rest.first, played.minOf { it.startTick })
                assertTrue("$edited $role", played.maxOf { it.endTick } > rest.last - RELEASE)
            }
        }
    }

    @Test
    fun `세기를 바꾸면 손으로 고친 음표도 함께 여려지고 세진다`() {
        val song = pasted(fourChords, hasTune = true).shortened()
        fun MelodyScore.velocities() = ChordRole.entries.flatMap { role -> lastNotesOf(role).map { it.velocity } }

        val (soft, loud) = listOf("여리게", "세게").map { song.redoingLast(changes.getValue(it)).velocities() }

        song.velocities().forEachIndexed { index, velocity -> assertTrue("$index", soft[index] < velocity && velocity < loud[index]) }
    }

    @Test
    fun `화음 사이에 다른 화음을 끼우는 변주를 켰다 꺼도, 반주를 모두 지운 화음은 지운 그대로다`() {
        val plain = pasted(fourChords.copy(variation = ChordVariation(pattern = ChordPattern.UP_AND_DOWN)), hasTune = false)
        val original = plain.chordSections.last().song
        val song = plain.editing(accompaniment) { _, note -> note.takeIf { it.startTick < plain.lastChordStart } }

        listOf(ChordSubstitution.SECONDARY_DOMINANT, ChordSubstitution.TRITONE_SUBSTITUTE, ChordSubstitution.CHROMATIC_SLIDE).forEach {
            val changed = song.redoingLast { sample -> sample.copy(variation = sample.variation + it) }
            assertEquals("$it", song.inOrder, changed.redoingLast { original }.inOrder)
        }
    }

    @Test
    fun `치는 방식이나 보이싱을 바꾸면 고친 반주는 새로 치고 고친 가락은 남는다`() {
        val plain = pasted(sampleOf(ChordPattern.UP_AND_DOWN), hasTune = true)
        val song = plain.touchedUp()

        listOf(ChordPattern.PULSE, ChordVoicing.OPEN).forEach { technique ->
            val (new, played) = listOf(song, plain).map { score -> score.redoingLast { it.copy(variation = it.variation + technique) } }
            accompaniment.forEach { assertEquals("$technique $it", played.lastNotesOf(it), new.lastNotesOf(it)) }
            assertEquals("$technique", song.lastNotesOf(ChordRole.TUNE), new.lastNotesOf(ChordRole.TUNE))
        }
    }

    @Test
    fun `당겨 친 음은 마디 앞에 있어도 다음 화음의 것이라, 다음 화음을 바꾸면 고친 음도 새 화음의 음으로 옮겨 간다`() {
        val plain = fourChords.copy(variation = ChordVariation(pattern = ChordPattern.ANTICIPATION))
        val walking = plain.copy(variation = plain.variation + ChordBassLine.WALKING)
        val (first, second, third, fourth) = plain.progression.links
        val sharing = plain.copy(
            progression = plain.progression.copy(links = listOf(first, second, third.copy(halves = 1), fourth.copy(halves = 1))),
        )

        listOf(plain, walking, sharing).forEach { sample ->
            val song = paste(sample).performance.score.shortened()
            val pushedAt = song.chordSections.last().cues[1].startTick - EIGHTH
            fun MelodyScore.pushed() = lastNotesOf(ChordRole.CHORDS).filter { it.startTick == pushedAt }.pitchClasses

            val changed = song.redoingLast(replacing(1, chordOf(PitchLetter.G, ChordKind.MAJOR)))

            assertEquals("$sample", setOf(9, 0, 4), song.pushed())
            assertEquals("$sample", setOf(7, 11, 2), changed.pushed())
            val before = { score: MelodyScore -> score.lastNotesOf(ChordRole.CHORDS).filter { it.startTick < pushedAt } }
            assertEquals("$sample", before(song), before(changed))
        }
    }

    @Test
    fun `베이스를 바꾸면 고친 베이스만 새로 치고 나머지는 고친 그대로다`() {
        val plain = pasted(sampleOf(ChordPattern.UP_AND_DOWN), hasTune = true)
        val song = plain.touchedUp()

        ChordBassLine.entries.forEach { line ->
            val (new, played) = listOf(song, plain).map { score -> score.redoingLast { it.copy(variation = it.variation + line) } }

            assertEquals("$line", played.lastNotesOf(ChordRole.BASS), new.lastNotesOf(ChordRole.BASS))
            listOf(ChordRole.CHORDS, ChordRole.TUNE).forEach { assertEquals("$line", song.lastNotesOf(it), new.lastNotesOf(it)) }
        }
    }

    @Test
    fun `화음 하나의 베이스만 옮기면 고친 베이스는 그 음을 따라가고 위에서 고친 음표와 다른 화음은 그대로다`() {
        val song = MelodyScore().pastingFourChords().shortened()
        val slashed = song.redoingLast(changing { replacing(1, chords[1].copy(bassInterval = Interval.MINOR_THIRD)) })

        fun MelodyScore.bassAt(index: Int) = notesAt(index, ChordRole.BASS)
        assertEquals(setOf(0), slashed.bassAt(1).pitchClasses)
        assertEquals(song.bassAt(1).map { it.copy(midi = 0) }, slashed.bassAt(1).map { it.copy(midi = 0) })
        listOf(0, 2, 3).forEach { assertEquals("$it", song.bassAt(it), slashed.bassAt(it)) }
        assertEquals(song.lastNotesOf(ChordRole.CHORDS), slashed.lastNotesOf(ChordRole.CHORDS))
        val undone = slashed.redoingLast(replacing(1, fourChords.progression.chords[1]))
        accompaniment.forEach { assertEquals("$it", song.lastNotesOf(it), undone.lastNotesOf(it)) }
    }

    @Test
    fun `뼈대를 옮기면 가락이 달라진 마디만 새로 부르고, 나머지는 고친 가락 그대로다`() {
        val plain = pasted(fourChords, hasTune = true)
        val song = plain.shortened()
        fun MelodyScore.movingBar(bar: Int): MelodyScore {
            val placement = reopening(chordSections.last())
            return redoingLast { it.copy(tune = it.movingSkeleton(checkNotNull(singTune(it, placement)), bar, steps = 1)) }
        }

        val (new, played) = listOf(song, plain).map { it.movingBar(bar = 1) }

        val tune = ChordRole.TUNE
        val changedBars = (0..3).filter { played.notesAt(it, tune) != plain.notesAt(it, tune) }
        assertTrue("$changedBars", 1 in changedBars && changedBars.size < 4)
        (0..3).forEach { bar ->
            assertEquals("$bar", if (bar in changedBars) played.notesAt(bar, tune) else song.notesAt(bar, tune), new.notesAt(bar, tune))
        }
    }

    @Test
    fun `시작음을 바꾸면 고친 가락도 얹은 가락과 함께 옮겨 가고, 건반 끝에 닿았다가 되돌아와도 그대로다`() {
        val plain = pasted(fourChords, hasTune = true)
        val high = plain.editing(listOf(ChordRole.TUNE)) { index, note -> note.copy(midi = MelodyNote.PITCH_RANGE.last - index % 8) }
        val low = plain.editing(listOf(ChordRole.TUNE)) { index, note -> note.copy(midi = MelodyNote.PITCH_RANGE.first + index % 8) }
        val wide = plain.editing(listOf(ChordRole.TUNE)) { index, note ->
            note.copy(midi = if (index % 2 == 0) MelodyNote.PITCH_RANGE.first else MelodyNote.PITCH_RANGE.last)
        }
        val original = plain.chordSections.last().song

        PitchName.COMMON.forEach { root ->
            fun MelodyScore.keys() = lastNotesOf(ChordRole.TUNE).keys
            val start = changing { startingOn(root) }
            val distance = plain.redoingLast(start).keys().first() - plain.keys().first()
            val moved = plain.shortened().redoingLast(start)
            assertEquals("$root", plain.keys().map { it + distance }, moved.keys())

            listOf(high, low, wide).forEach { song ->
                val there = song.redoingLast(start)
                assertTrue("$root ${there.keys()}", there.keys().all { it in MelodyNote.PITCH_RANGE })
                assertEquals("$root", song.keys().map { (it + distance).mod(12) }, there.keys().map { it % 12 })
                assertEquals("$root", song.inOrder, there.redoingLast { original }.inOrder)
            }
        }
    }

    @Test
    fun `건반 끝까지 옮겨 둔 음표도 화음을 바꾸면 롤에 보이는 건반에 놓인다`() {
        val lowMelody = MelodyNoteLayer(MelodyInstrument.LEAD, List(64) { MelodyNote(it * BEAT, BEAT, MelodyNote.PITCH_RANGE.first) })
        val plain = pasted(fourChords, hasTune = true).let { it.copy(layers = it.layers + lowMelody) }
        val under = MelodyScore(layers = listOf(lowMelody)).pastingFourChords()
        listOf(plain, under).forEach { song ->
            val roles = song.chordSections.last().parts.map { it.role }
            listOf<(Int) -> Int>({ 96 - it % 8 }, { 24 + it % 8 }, { 24 + it * 7 % 73 }).forEach { keyAt ->
                val edited = song.editing(roles) { index, note -> note.copy(midi = keyAt(index)) }
                others.forEach { chord ->
                    val changed = edited.redoingLast(replacing(1, chord))
                    roles.forEach { role ->
                        assertTrue("$chord $role", changed.notesAt(1, role).all { it.midi in MelodyNote.PITCH_RANGE && it.lengthTick > 0 })
                    }
                }
            }
        }
    }

    @Test
    fun `두 건반이 한 건반으로 모여도 서로 덮이지 않는다`() {
        val plain = pasted(fourChords.copy(variation = ChordVariation(pattern = ChordPattern.UP_AND_DOWN)), hasTune = true)
        val crowded = plain.editing(accompaniment) { index, note ->
            note.copy(midi = MelodyNote.PITCH_RANGE.last - index % 8, lengthTick = 4 * EIGHTH)
        }
        others.forEach { chord ->
            accompaniment.forEach { role ->
                val notes = crowded.redoingLast(replacing(1, chord)).notesAt(1, role)
                notes.groupBy { it.midi }.values.forEach { same ->
                    same.zipWithNext { note, next -> assertTrue("$chord $role $note $next", note.endTick <= next.startTick) }
                }
            }
        }
    }

    @Test
    fun `가락을 들여다보면 손으로 고친 음표가 보인다`() {
        val song = pasted(fourChords, hasTune = true).touchedUp()
        val section = song.chordSections.last()

        fun List<MelodyNote>.shapesFrom(tick: Int) = map { Triple(it.startTick - tick, it.lengthTick, it.midi) }
        val sung = checkNotNull(singTune(section.song, song.reopening(section))).notes.sorted()

        assertEquals(song.notesOf(section, ChordRole.TUNE).shapesFrom(section.startTick), sung.shapesFrom(0))
    }

    @Test
    fun `우연에 맡긴 것도 붙인 뒤에는 바꾸지 않은 화음의 음표가 그대로다`() =
        listOf(ChordPattern.ALEATORIC, ChordPattern.STOCHASTIC).forEach { pattern ->
            val song = pasted(fourChords.copy(variation = ChordVariation(pattern = pattern)), hasTune = false)
            val changed = song.redoing(song.chordSections.last(), Random(seed = 100), replacing(1, others.first()))

            accompaniment.forEach { role ->
                listOf(0, 2, 3).forEach { assertEquals("$pattern $role $it", song.notesAt(it, role), changed.notesAt(it, role)) }
            }
            assertNotEquals("$pattern", song.notesAt(1, ChordRole.CHORDS), changed.notesAt(1, ChordRole.CHORDS))
        }

    @Test
    fun `손으로 음표를 남긴 화음만 빼서 아무 소리도 남지 않으면 흐름도 사라진다`() {
        val plain = pasted(fourChords, hasTune = true)
        val song = plain.editing(ChordRole.entries) { _, note -> note.takeIf { it.startTick >= plain.lastChordStart } }

        val changed = song.redoingLast(changing { removing(links.lastIndex) })

        assertEquals(song.reopening(song.chordSections.last()).score, changed)
    }

    @Test
    fun `손으로 음표를 남긴 화음을 빼서 조용해진 부분도, 그 화음을 다시 이으면 고친 그대로다`() {
        val plain = pasted(fourChords, hasTune = true)
        ChordRole.entries.forEach { role ->
            val song = plain.editing(listOf(role)) { _, note -> note.takeIf { it.startTick >= plain.lastChordStart } }
            val cut = song.redoingLast(changing { removing(links.lastIndex) })

            assertEquals("$role", song.inOrder, cut.redoingLast { plain.chordSections.last().song }.inOrder)
        }
    }

    @Test
    fun `고친 음표가 앱이 새 화음에서 칠 음표와 똑같아도, 되돌리면 고친 그대로다`() {
        val plain = pasted(fourChords, hasTune = false)
        others.forEach { chord ->
            val changed = plain.redoingLast(replacing(1, chord))
            val section = changed.chordSections.last()
            val song = accompaniment.fold(plain) { score, role ->
                val played = changed.notesOf(section, role)
                score.editing(plain.chordSections.last(), role) { index, note -> played.getOrNull(index) ?: note }
            }

            val back = song.redoingLast(replacing(1, chord)).redoingLast { plain.chordSections.last().song }
            assertEquals("$chord", song.inOrder, back.inOrder)
        }
    }

    @Test
    fun `끝 화음을 뺐다가 다시 이으면 고친 그대로고, 다른 화음을 이으면 앱이 새로 친다`() {
        val plain = pasted(fourChords, hasTune = true)
        val song = plain.shortened()
        val other = plain.chordSections.last().song.progression.links.last().copy(chord = others.last())

        val (cut, cutPlain) = listOf(song, plain).map { it.redoingLast(changing { removing(links.lastIndex) }) }

        assertEquals(song.inOrder, cut.redoingLast { plain.chordSections.last().song }.inOrder)
        val (extended, played) = listOf(cut, cutPlain).map { it.redoingLast(changing { plus(other) }) }
        ChordRole.entries.forEach { assertEquals("$it", played.notesAt(3, it), extended.notesAt(3, it)) }
    }

    @Test
    fun `반주를 모두 지운 화음도 다른 화음으로 바꾸면 들리고, 일부만 지웠으면 지운 채로 옮긴다`() {
        val plain = pasted(fourChords, hasTune = true)
        fun without(roles: List<ChordRole>): MelodyScore {
            val section = plain.chordSections.last()
            val erased = section.startTick + section.cues[1].startTick until section.startTick + section.cues[2].startTick
            return plain.editing(roles) { _, note -> note.takeIf { it.startTick !in erased } }
        }
        val change = replacing(1, others.last())
        val played = plain.redoingLast(change)

        val silenced = without(accompaniment)
        accompaniment.forEach { assertEquals("$it", played.notesAt(1, it), silenced.redoingLast(change).notesAt(1, it)) }
        (changes - setOf("바꾸기", "끼우기", "빼기", "옮기기", "줄이기")).forEach { (name, other) ->
            accompaniment.forEach { assertTrue("$name $it", silenced.redoingLast(other).notesAt(1, it).isEmpty()) }
        }

        accompaniment.forEach { role ->
            val thinned = without(listOf(role)).redoingLast(change)
            accompaniment.forEach { assertEquals("$role $it", it == role, thinned.notesAt(1, it).isEmpty()) }
        }
        assertTrue(without(listOf(ChordRole.TUNE)).redoingLast(change).notesAt(1, ChordRole.TUNE).isEmpty())
    }
}
