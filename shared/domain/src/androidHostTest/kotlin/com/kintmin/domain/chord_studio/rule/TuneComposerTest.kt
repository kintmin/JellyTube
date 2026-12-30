package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordRole
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTechnique
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.SungTune
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.domain.chord_studio.model.Tune
import com.kintmin.domain.chord_studio.model.TuneContour
import com.kintmin.domain.chord_studio.model.TuneForm
import com.kintmin.domain.chord_studio.model.TuneOrnament
import com.kintmin.domain.chord_studio.model.TuneRhythm
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class TuneComposerTest {

    private val longOnes = POSSIBLE_PROGRESSIONS.filter { it.chords.size > 1 }
    private val someOfThem = longOnes.filterIndexed { index, _ -> index % 11 == 0 }

    /** 리듬과 짜임, 꾸밈을 모두 짝지은 가락. 뼈대는 아직 그리지 않았다. */
    private val shapes: List<Tune> = TuneRhythm.entries.flatMap { rhythm ->
        TuneForm.entries.flatMap { form ->
            TuneOrnament.entries.map { ornament -> Tune(emptyList(), tonicPitchClass = 0, rhythm, TuneContour.ARCH, form, ornament) }
        }
    }.mapIndexed { index, tune ->
        tune.copy(contour = TuneContour.entries[index % TuneContour.entries.size], isFlipped = index % 2 == 0)
    }

    private fun sampleOf(progression: ChordProgression, vararg techniques: ChordTechnique) =
        ChordSample.Varied(progression, techniques.fold(ChordVariation(), ChordVariation::plus))

    private fun ChordSample.Varied.sing(tune: Tune, placement: ChordPlacement? = null): SungTune =
        checkNotNull(singTune(copy(tune = tune), placement))

    private fun ChordSample.Varied.tunes(placement: ChordPlacement? = null): List<Tune> =
        recommendTunes(this, placement, feeling = null, count = 6)

    private val SungTune.keys: List<Int> get() = skeleton.map { it.midi }

    private fun chordOf(root: PitchLetter, kind: ChordKind = ChordKind.MAJOR) = Chord(PitchName(root), kind)

    @Test
    fun `느낌마다 서로 다르게 들리는 것을 권하고, 더 달라고 하면 앞의 것 뒤에 잇는다`() {
        val sample = sampleOf(longOnes.first())
        (listOf(null) + ChordFeeling.entries).forEach { feeling ->
            val (first, more) = listOf(6, 12).map { count -> recommendTunes(sample, placement = null, feeling, count) }

            assertEquals("$feeling", first, more.take(6))
            assertEquals("$feeling", 12, more.map { sample.sing(it).notes }.distinct().size)
        }
    }

    @Test
    fun `화음이 하나뿐이라 모양을 바꿔도 같은 소리가 되는 것은 한 번만 권한다`() {
        val sample = sampleOf(progressionOf(listOf(chordOf(PitchLetter.C))))
        ChordFeeling.entries.forEach { feeling ->
            val heard = recommendTunes(sample, placement = null, feeling, count = 100).map { sample.sing(it).notes }

            assertEquals("$feeling", heard.distinct(), heard)
        }
    }

    @Test
    fun `마디마다 그때 화음의 음 하나를 딛고, 보이싱을 바꿔도 가락은 그대로다`() = longOnes.forEach { progression ->
        val sample = sampleOf(progression)
        sample.tunes().forEach { tune ->
            val sung = sample.sing(tune)

            assertEquals("$progression", progression.chords.indices.toList(), sung.skeleton.flatMap { it.chordIndices })
            sung.skeleton.zip(progression.chords) { note, chord ->
                assertTrue("$chord $note", note.midi % 12 in chord.pitchClasses)
                assertTrue("$chord $note", sung.notes.any { it.midi == note.midi && it.startTick in note.startTick until note.endTick })
            }
            ChordVoicing.entries.forEach { voicing ->
                assertEquals("$progression $voicing", sung, sampleOf(progression, voicing).sing(tune))
            }
        }
    }

    @Test
    fun `어떻게 바꾸고 쳐도 가락은 한 번에 한 음씩, 화음이 울리는 동안에만 부른다`() {
        val random = Random(seed = 1)
        val techniques = ChordPattern.entries + Scale.entries.map(::ScaleChange) + ChordSubstitution.entries
        val placements = listOf(null) + EMPTY_SONGS.map { it.atStart() }
        val combinations = (someOfThem + someOfThem.map { it.take(it.chords.size - 1).cutShort }).flatMap { progression ->
            techniques.flatMap { technique -> placements.map { Triple(progression, technique, it) } }
        }

        combinations.forEach { (progression, technique, placement) ->
            val sample = sampleOf(progression, technique).copy(tune = shapes.random(random))
            val name = "${placement?.score?.beatsPerBar}박 $technique $progression"
            val score = performChords(sample, ChordPattern.BLOCK, MelodyInstrument.LEAD, placement = placement).score
            val tune = (score.layers.last() as MelodyNoteLayer).notes

            assertTrue(name, tune.all { it.startTick >= 0 && it.lengthTick > 0 && it.midi in LOWEST_KEY..HIGHEST_KEY })
            tune.zipWithNext { note, next -> assertTrue("$name $note $next", note.endTick <= next.startTick) }
            assertTrue("$name ${tune.last()}", tune.last().endTick <= score.chordSections.single().lengthTick)
        }
    }

    @Test
    fun `박을 셋으로 나눠 흔드는 방식으로 치면 가락도 박의 뒤를 늦춰 부른다`() {
        fun offBeatsUnder(pattern: ChordPattern) = someOfThem.map { sampleOf(it, pattern) }
            .flatMap { sample -> sample.tunes().flatMap { sample.sing(it).notes } }
            .map { it.startTick % BEAT }.toSet() - 0

        listOf(ChordPattern.SWING, ChordPattern.CHARLESTON, ChordPattern.COMPOUND_METER).forEach {
            assertEquals("$it", setOf(2 * TRIPLET), offBeatsUnder(it))
        }
        assertEquals(setOf(EIGHTH), offBeatsUnder(ChordPattern.BLOCK))
    }

    @Test
    fun `마디마다 적힌 화음은 그 마디를 들려주는 동안 차례로 울리는 화음이다`() {
        (ChordPattern.entries + ChordSubstitution.entries).forEach { technique ->
            val sample = sampleOf(longOnes.first(), technique).copy(tune = shapes.first())
            val performance = performChords(sample, ChordPattern.BLOCK, MelodyInstrument.LEAD)

            checkNotNull(singTune(sample, placement = null)).skeleton.forEach { bar ->
                val heard = (bar.startTick until bar.endTick step BEAT / 4).map { performance.chordIndexAt(performance.score.msOf(it)) }
                assertEquals("$technique $bar", heard.distinct(), bar.chordIndices)
            }
        }
    }

    @Test
    fun `마지막 마디가 반만 남아도 부르는 음은 모두 소리가 난다`() {
        val sample = sampleOf(progressionOf(List(3) { chordOf(PitchLetter.C) }), ChordPattern.DIMINUTION)

        shapes.forEach { tune -> assertTrue("$tune", sample.sing(tune).notes.all { it.lengthTick > 0 }) }
    }

    @Test
    fun `리듬과 짜임, 꾸밈을 바꿔도 고른 뼈대는 그대로고, 굴곡을 바꾸면 새로 그린다`() = (1..9).forEach { barCount ->
        val chords = List(barCount) { chordOf(PitchLetter.entries[it % 7]) }
        val sample = sampleOf(progressionOf(chords))
        val skeleton = sample.tunes().first().skeleton

        shapes.forEach { assertEquals("$barCount $it", skeleton, sample.sing(it.copy(skeleton = skeleton)).keys) }
        val redrawn = TuneContour.entries.map { redrawTune(sample, placement = null, shapes.first().copy(contour = it)).skeleton }
        assertTrue("$barCount $redrawn", barCount == 1 || redrawn.distinct().size > 1)
    }

    @Test
    fun `어느 리듬이든 많이 꾸미면 뼈대는 그대로 두고, 맺는 마디까지 가는 동안 마디마다 하나꼴로는 음을 더 넣는다`() = EMPTY_SONGS.forEach { song ->
        val chords = listOf(PitchLetter.C, PitchLetter.F, PitchLetter.G, PitchLetter.C).map(::chordOf)
        val sample = sampleOf(progressionOf(chords))
        fun sing(tune: Tune, ornament: TuneOrnament) = sample.sing(tune.copy(ornament = ornament), song.atStart())

        shapes.forEach { tune ->
            val (normal, rich) = listOf(TuneOrnament.NORMAL, TuneOrnament.RICH).map { sing(tune, it) }
            assertEquals("${song.beatsPerBar}박 $tune", normal.keys, rich.keys)
            assertTrue("${song.beatsPerBar}박 $tune", rich.notes.size - normal.notes.size >= chords.size - 1)
        }
    }

    @Test
    fun `다섯으로 세는 곡에서는 어느 리듬이든 넷째 박에서 끊기지 않고 마지막 박에서도 부른다`() {
        val placement = MelodyScore(beatsPerBar = 5).atStart()
        val song = SongTheme.RAINY_WINDOW.run { songOver(flows.first().progression, placement) }

        TuneRhythm.entries.forEach { rhythm ->
            val sung = checkNotNull(singTune(song.copy(tune = song.tune?.copy(rhythm = rhythm)), placement))

            assertTrue("$rhythm", sung.notes.any { it.startTick % (5 * BEAT) >= 4 * BEAT })
        }
    }

    @Test
    fun `뼈대는 굴곡의 이름대로 움직인다`() {
        fun minor(root: PitchLetter) = chordOf(root, ChordKind.MINOR)
        val (c, f, g) = listOf(PitchLetter.C, PitchLetter.F, PitchLetter.G).map(::chordOf)
        val (d, e, a) = listOf(PitchLetter.D, PitchLetter.E, PitchLetter.A).map(::minor)
        val majors = listOf(listOf(c, a, f, c), listOf(c, g, a, f), listOf(a, f, c, g), listOf(c, e, f, g))
        val loops = majors.plusElement(listOf(a, d, chordOf(PitchLetter.E), a))

        loops.flatMap { listOf(it, it + it.drop(1), it + it) }.forEach { chords ->
            val skeletons = TuneContour.entries.associateWith { contour ->
                redrawTune(sampleOf(progressionOf(chords)), placement = null, shapes.first().copy(contour = contour)).skeleton
            }
            skeletons.forEach { (contour, keys) ->
                val moves = keys.zipWithNext { key, next -> next - key }
                val isNamedSo = when (contour) {
                    TuneContour.ARCH -> keys.max() > maxOf(keys.first(), keys.last())
                    TuneContour.FALL -> keys.last() < keys.first()
                    TuneContour.RISE -> keys.last() > keys.first()
                    TuneContour.WAVE -> moves.filter { it != 0 }.zipWithNext().count { (move, next) -> move * next < 0 } >= 2
                    TuneContour.STAY -> keys.dropLast(if (keys.size > 4) 3 else 1).let { it.max() - it.min() <= 5 }
                    TuneContour.SOAR -> keys.average() > skeletons.values.flatten().average()
                }
                assertTrue("$contour $chords $keys", isNamedSo)
            }
        }
    }

    @Test
    fun `가락을 바꾸거나 고쳐도 화음과 베이스의 소리는 그대로다`() = someOfThem.forEach { progression ->
        val sample = sampleOf(progression)
        val chords = sample.tunes().map { tune ->
            performChords(sample.copy(tune = tune), ChordPattern.BLOCK, MelodyInstrument.LEAD).score.layers.take(2)
        }

        assertEquals("$progression", 1, chords.distinct().size)
    }

    @Test
    fun `베이스를 다른 음으로 옮겨도 부르던 가락은 그대로다`() = someOfThem.forEach { progression ->
        sampleOf(progression).tunes().forEach { tune ->
            assertEquals("$progression", sampleOf(progression).sing(tune), sampleOf(progression.slashed).sing(tune))
        }
    }

    @Test
    fun `화음을 더 이어도 고른 뼈대는 그대로고 새 마디만 이어 부른다`() = someOfThem.forEach { progression ->
        val shorter = progression.take(progression.chords.size - 2)
        sampleOf(shorter).tunes().forEach { tune ->
            val sung = sampleOf(progression).sing(tune).keys

            assertEquals("$progression", tune.skeleton, sung.take(shorter.chords.size))
            assertEquals("$progression", progression.chords.size, sung.size)
        }
    }

    @Test
    fun `화음을 하나씩 더 이어도 앞서 듣던 가락은 맺던 자리만 달라진다`() {
        val chords = SongTheme.RAINY_WINDOW.flows.flatMap { it.progression.chords }.take(20)
        fun ChordSample.Varied.grownTo(count: Int) = copy(progression = progression.copy(links = progressionOf(chords.take(count)).links))

        shapes.forEachIndexed { index, shape ->
            val drawnFor = index % 9 + 1
            val placement = EMPTY_SONGS[index / 2 % EMPTY_SONGS.size].atStart()
            val sample = sampleOf(progressionOf(chords.take(drawnFor)))
            val tuned = sample.copy(tune = redrawTune(sample, placement, shape))
            (drawnFor..chords.size).map { checkNotNull(singTune(tuned.grownTo(it), placement)) }.zipWithNext { before, after ->
                assertEquals("$drawnFor $shape", before.keys.dropLast(1), after.keys.take(before.keys.size - 1))
                // 맺던 마디로 다가가던 음은 새 음을 따라간다.
                val settledTick = before.skeleton.dropLast(1).lastOrNull()?.startTick ?: 0
                val (heard, kept) = listOf(before, after).map { sung -> sung.notes.filter { it.startTick < settledTick } }
                assertEquals("$drawnFor $shape", heard, kept)
            }
        }
    }

    @Test
    fun `맺은 가락의 뒤를 이으면 처음의 리듬으로 돌아와 새로 시작한다`() = (2..8).forEach { drawnFor ->
        val chords = SongTheme.FIRST_SNOW.flows.first().progression.chords.let { it + it }
        shapes.filter { it.ornament == TuneOrnament.NORMAL }.forEach { shape ->
            val tune = sampleOf(progressionOf(chords.take(drawnFor))).let { redrawTune(it, placement = null, shape) }
            val rhythms = sampleOf(progressionOf(chords.take(drawnFor + 2))).sing(tune).rhythms

            assertEquals("$drawnFor $shape", rhythms.first(), rhythms[drawnFor])
        }
    }

    @Test
    fun `처음의 화음으로 돌아가면 가락도 처음으로 돌아와 새로 맺는다`() = ThemeFlow.entries.forEach { flow ->
        val song = flow.theme.songOver(flow.progression, placement = null)
        val (chords, tonality) = flow.progression.let { it.chords to checkNotNull(it.tonality) }

        (1..chords.size).forEach { count ->
            val grown = song.copy(progression = progressionOf(chords + chords.take(count), tonality = tonality))
            val keys = checkNotNull(singTune(grown, placement = null)).keys
            val returned = keys.drop(checkNotNull(song.tune).skeleton.size)
            assertEquals("$flow $count", keys.take(returned.size - 1), returned.dropLast(1))

            val (tonic, end) = tonality.tonic.pitchClass to chords[count - 1].pitchClasses
            if (tonic in end && (tonic + 11) % 12 !in end) assertEquals("$flow $count", tonic, returned.last() % 12)
        }
    }

    /** 이 테마로 [chords] 를 다 친 뒤 곡의 처음으로 돌아가 한 번 더 치는 것. */
    private fun ThemeFlow.playingTwice(chords: List<Chord>): ChordSample.Varied {
        val once = progressionOf(chords, tonality = progression.tonality)
        val twice = progressionOf(chords + chords, tonality = progression.tonality).copy(returns = setOf(once.links.sumOf { it.halves }))
        return theme.songOver(progression, placement = null).copy(progression = twice)
    }

    @Test
    fun `곡의 처음으로 돌아가면 어디서 돌아가든, 어느 길이로 그린 가락이든 처음의 뼈대와 리듬을 다시 부른다`() = ThemeFlow.entries.forEach { flow ->
        val chords = flow.progression.chords
        val aside = flow.theme.flows.last { it != flow }.progression.movedTo(flow.progression.tonic).chords.take(4)
        listOf(chords.take(4), chords.take(4) + aside, chords, chords + aside).map { flow.playingTwice(it) }.forEach { song ->
            for (form in TuneForm.entries) for (drawnFor in listOf(2, 4, song.progression.links.size)) {
                val drawnOver = song.copy(progression = song.progression.take(drawnFor))
                val sung = song.sing(redrawTune(drawnOver, placement = null, checkNotNull(song.tune).copy(form = form)))
                val name = "$flow $form $drawnFor ${song.progression.returns}"

                val (keys, keysAgain) = sung.keys.chunked(sung.keys.size / 2)
                assertEquals(name, keys.dropLast(1), keysAgain.dropLast(1))
                val (rhythms, rhythmsAgain) = sung.rhythms.chunked(sung.rhythms.size / 2)
                assertEquals(name, rhythms.dropLast(1), rhythmsAgain.dropLast(1))
            }
        }
    }

    @Test
    fun `돌아간 자리의 첫 화음을 바꾸거나 나누거나 빼도 나머지 마디는 처음의 가락이다`() = ThemeFlow.entries.forEach { flow ->
        val song = flow.playingTwice(flow.progression.chords)
        val twice = song.progression
        val replaced = twice.replacing(8, Chord(flow.progression.tonic, ChordKind.AUGMENTED))
        listOfNotNull(replaced, twice.splitting(8), twice.removing(8)).forEach { changed ->
            val sung = song.copy(progression = changed).sing(checkNotNull(song.tune))
            val barsInSlot = sung.keys.size / 16

            val (keys, keysAgain) = sung.keys.chunked(8 * barsInSlot).map { it.drop(barsInSlot).dropLast(1) }
            assertEquals("$flow", keys, keysAgain)
            val (rhythms, rhythmsAgain) = sung.rhythms.chunked(8 * barsInSlot).map { it.drop(barsInSlot).dropLast(1) }
            assertEquals("$flow", rhythms, rhythmsAgain)
        }
    }

    @Test
    fun `처음으로 돌아가는 화음 앞에 다른 화음을 끼워도 돌아가기 전의 마디는 그대로다`() = ThemeFlow.entries.forEach { flow ->
        val song = flow.playingTwice(flow.progression.chords + flow.progression.chords.takeLast(4))
        listOf(ChordSubstitution.SECONDARY_DOMINANT, ChordSubstitution.TRITONE_SUBSTITUTE).forEach { change ->
            val returned = song.copy(variation = ChordVariation(change))
            val passing = returned.copy(progression = returned.progression.copy(returns = emptySet()))
            val (expected, sung) = listOf(passing, returned).map { it.sing(checkNotNull(song.tune)) }

            assertEquals("$flow $change", expected.keys.take(12), sung.keys.take(12))
            assertEquals("$flow $change", expected.rhythms.take(12), sung.rhythms.take(12))
        }
    }

    @Test
    fun `이어 부르던 가락의 짜임을 바꾸면 뼈대는 그대로 두고 지금 길이에 맞춰 다시 짠다`() = someOfThem.forEach { progression ->
        val chords = progression.chords + progression.chords
        val tune = sampleOf(progression).tunes().first()
        val sample = sampleOf(progressionOf(chords)).copy(tune = tune)
        val sung = checkNotNull(singTune(sample, placement = null))

        TuneForm.entries.forEach { form ->
            val changed = sample.sing(checkNotNull(sample.changingForm(sung, form)))
            val redrawn = sample.sing(redrawTune(sample, placement = null, tune.copy(form = form)))

            assertEquals("$form $progression", sung.keys, changed.keys)
            assertEquals("$form $progression", redrawn.rhythms, changed.rhythms)
        }
    }

    @Test
    fun `시작음을 바꾸면 가락도 화음과 함께 통째로 옮겨 가고, 거기서 고친 뒤 되돌려도 나머지 마디는 그대로다`() {
        fun List<Int>.shape() = zipWithNext { key, next -> next - key }
        someOfThem.forEach { progression ->
            val sample = sampleOf(progression)
            // 이보다 넓은 가락은 어느 쪽으로 옮겨도 부를 수 있는 자리를 벗어날 수 있다.
            sample.tunes().filter { it.skeleton.max() - it.skeleton.min() <= 10 }.forEach { tune ->
                val sung = sample.sing(tune)
                PitchName.COMMON.forEach { start ->
                    val moved = sampleOf(progression.startingOn(start))
                    val movedSung = moved.sing(tune)
                    assertEquals("$start $progression", sung.notes.map { it.midi }.shape(), movedSung.notes.map { it.midi }.shape())

                    val edited = listOf(1, -1).firstNotNullOf { moved.copy(tune = tune).movingSkeleton(movedSung, bar = 0, steps = it) }
                    assertEquals("$start $progression", sung.keys.drop(1).shape(), sample.sing(edited).keys.drop(1).shape())
                }
            }
        }
    }

    @Test
    fun `화음을 바꾸면 그 화음에 없는 뼈대 음만 가장 가까운 화음음으로 옮긴다`() {
        val (major, minor) = listOf(ChordKind.MAJOR, ChordKind.MINOR).map { chordOf(PitchLetter.C, it) }
        val tune = shapes.first().copy(skeleton = listOf(76, 79))

        assertEquals(listOf(75, 79), sampleOf(progressionOf(listOf(minor, major))).sing(tune).keys)
    }

    @Test
    fun `뼈대 음 하나를 옮기면 그 마디만 화음의 바로 옆 음으로 옮겨 앉고, 더 갈 데가 없으면 옮기지 않는다`() {
        someOfThem.forEach { progression ->
            val sample = sampleOf(progression)
            val tune = sample.tunes().first()
            val sung = sample.sing(tune)
            fun check(bar: Int, steps: Int, expected: Int?) = assertEquals(
                "$progression $bar",
                expected?.let { sung.keys.take(bar) + it + sung.keys.drop(bar + 1) },
                sample.copy(tune = tune).movingSkeleton(sung, bar, steps)?.let { sample.sing(it).keys },
            )

            sung.skeleton.forEachIndexed { bar, note ->
                check(bar, steps = -1, expected = note.choices.lastOrNull { it < note.midi })
                check(bar, steps = 1, expected = note.choices.firstOrNull { it > note.midi })
            }
        }
    }

    @Test
    fun `화음을 바꾼 채 다른 마디를 고쳐도, 화음을 되돌리면 고른 뼈대 음이 돌아온다`() {
        val (major, minor) = listOf(ChordKind.MAJOR, ChordKind.MINOR).map { chordOf(PitchLetter.C, it) }
        val changed = sampleOf(progressionOf(listOf(minor, major)))
        val tune = shapes.first().copy(skeleton = listOf(76, 79))

        val moved = checkNotNull(changed.copy(tune = tune).movingSkeleton(changed.sing(tune), bar = 1, steps = 1))

        assertEquals(listOf(76, 84), sampleOf(progressionOf(listOf(major, major))).sing(moved).keys)
    }

    @Test
    fun `첫 화음으로 돌아오면 으뜸음에서 맺되, 화음과 반음으로 부딪치는 음에서는 맺지 않는다`() = ChordKind.entries.forEach { kind ->
        val home = chordOf(PitchLetter.C, kind)
        val restful = home.pitchClasses.filterNot { (it + 11) % 12 in home.pitchClasses }.ifEmpty { home.pitchClasses }
        val sample = sampleOf(progressionOf(listOf(home, chordOf(PitchLetter.F), chordOf(PitchLetter.G), home)))

        sample.tunes().forEach { tune ->
            assertTrue("$kind ${tune.skeleton}", tune.skeleton.last() % 12 in if (0 in restful) listOf(0) else restful)
        }
    }

    @Test
    fun `조를 아는 흐름에서는 어느 화음에서 시작하든 가락이 그 조와 화음의 음만 부른다`() = ThemeFlow.entries.forEach { flow ->
        val sample = sampleOf(flow.progression)
        val scale = checkNotNull(flow.progression.tonality).pitchClasses

        shapes.forEach { shape ->
            val sung = sample.sing(redrawTune(sample, placement = null, shape))
            sung.notes.forEach { note ->
                // 다음 마디를 앞당겨 부르는 음은 다음 화음의 음이다.
                val chords = sung.skeleton.filter { note.startTick in it.startTick - BEAT until it.endTick }.flatMap { it.chordIndices }
                val isInKey = note.midi % 12 in scale || chords.any { note.midi % 12 in sample.progression.chords[it].pitchClasses }
                assertTrue("$flow $shape $note", isInKey)
            }
        }
    }

    @Test
    fun `조가 같은 흐름으로 바꾸면 첫 화음이 달라도 새 화음에 있는 뼈대 음은 제 높이에 남는다`() {
        val (c, g) = listOf(PitchLetter.C, PitchLetter.G).map(::chordOf)
        val tune = shapes.first().copy(skeleton = listOf(79, 79))
        val tonality = Tonality(c.root, Scale.IONIAN)

        listOf(listOf(c, c), listOf(g, c)).forEach { chords ->
            assertEquals("$chords", listOf(79, 79), sampleOf(progressionOf(chords, tonality = tonality)).sing(tune).keys)
        }
    }

    @Test
    fun `음계를 바꾸면 가락도 그 음계의 음만 부른다`() = Scale.entries.forEach { scale ->
        val chords = listOf(PitchLetter.C, PitchLetter.F, PitchLetter.G, PitchLetter.C).map(::chordOf)
        val sample = sampleOf(progressionOf(chords), ScaleChange(scale))

        shapes.forEach { tune ->
            val heard = sample.sing(tune).notes.map { it.midi % 12 }.toSet()
            assertTrue("$scale $heard", scale.pitchClasses.containsAll(heard))
        }
    }

    /** 화음이 울리는 동안 가장 오래 부르는 음의 종류. 여럿이 똑같이 길면 모두 담는다. */
    private fun List<MelodyNote>.longestIn(ticks: IntRange): Set<Int> = toneTicksIn(listOf(ticks)).let { tones ->
        tones.filterValues { it == tones.values.max() }.keys
    }

    @Test
    fun `가락은 두고 화음을 바꾸면 가락은 음표까지 그대로고, 바뀐 화음은 저마다 가장 오래 부르는 음을 품는다`() {
        val songs = ThemeFlow.entries.map { it.theme.songOver(it.progression, placement = null) } +
            someOfThem.flatMap { progression -> sampleOf(progression).run { tunes().map { copy(tune = it) } } }

        songs.forEach { song ->
            val sung = checkNotNull(singTune(song, placement = null)).notes
            val changed = song.copy(variation = song.variation + ChordSubstitution.REHARMONIZATION)
            val spans = voicedProgressionOf(changed).playedBy(changed.variation).spansOf(ChordRole.CHORDS)

            assertEquals("$song", sung, checkNotNull(singTune(changed, placement = null)).notes)
            spans.forEach { span ->
                val longest = sung.longestIn(span.ticks)
                assertTrue("$song $longest ${span.chord.tones}", longest.isEmpty() || longest.any { it in span.chord.tones })
            }
        }
    }

    @Test
    fun `앞 마디까지 부른 가락이 있으면 그 끝에서 멀리 뛰지 않고 이어 간다`() = (67..81).forEach { last ->
        val before = MelodyNoteLayer(MelodyInstrument.LEAD, listOf(MelodyNote(0, BAR, last)))
        val placement = ChordPlacement(MelodyScore(layers = listOf(before)), layerIndex = null, tuneLayerIndex = 0, startTick = BAR)

        sampleOf(longOnes.first()).tunes(placement).forEach { tune ->
            assertTrue("$last ${tune.skeleton}", abs(tune.skeleton.first() - last) <= 7)
        }
    }

    @Test
    fun `가락은 피아노 화음이면 함께 피아노로 아니면 다른 소리로 부르고, 이어 부를 레이어가 있으면 그 레이어의 소리를 따른다`() {
        val sample = sampleOf(longOnes.first())
        val instruments = MelodyInstrument.entries.filterNot { it.isDrums }

        instruments.flatMap { chords -> (instruments + null).map { chords to it } }.forEach { (chords, before) ->
            val placement = before?.let {
                val sung = MelodyNoteLayer(it, listOf(MelodyNote(0, BAR, 72)))
                ChordPlacement(MelodyScore(layers = listOf(sung)), layerIndex = null, tuneLayerIndex = 0, startTick = BAR)
            }
            val performance = performChords(sample.copy(tune = sample.tunes().first()), ChordPattern.BLOCK, chords, placement = placement)
            val heard = performance.score.layers.map { (it as MelodyNoteLayer).instrument }

            val isPianoOnly = chords == MelodyInstrument.PIANO && (before ?: chords) == MelodyInstrument.PIANO
            assertEquals("$chords $before", isPianoOnly, heard.first() == heard.last())
            assertEquals("$chords $before", before ?: heard.last(), heard.last())
        }
    }
}
