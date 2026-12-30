package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordBassLine
import com.kintmin.domain.chord_studio.model.ChordDynamics
import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.ChordTempo
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.chord_studio.model.ScaleChange
import com.kintmin.domain.chord_studio.model.SongForm
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.rule.BassGuitarVoice
import com.kintmin.domain.melody_studio.rule.BlockSynth
import com.kintmin.domain.melody_studio.rule.ChipSynth
import com.kintmin.musictheory.ChordConnection
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChordPerformerTest {

    private val changes = Scale.entries.map(::ScaleChange) + ChordSubstitution.entries
    private val shapes: List<ChordSample.Plain> =
        ChordKind.entries.map { ChordSample.Single(it) } + ChordConnection.entries.map { ChordSample.Connected(it) }
    private val sixChords = POSSIBLE_PROGRESSIONS.filter { it.links.size == 6 }.filterIndexed { index, _ -> index % 5 == 0 }
    private val linked: List<ChordSample.Plain> =
        (POSSIBLE_PROGRESSIONS + sixChords.map { it.slashed }).map { ChordSample.Linked(it) }
    private val uneven: List<ChordSample.Plain> = (sixChords + sixChords.map { it.slashed }).map { ChordSample.Linked(it.uneven) }
    private val cutShort: List<ChordSample.Plain> =
        sixChords.flatMap { listOf(it.cutShort, it.uneven.cutShort) }.map { ChordSample.Linked(it) }

    /** 화음마다의 칸 없이 모든 음을 한 줄로 세워 치는 방식. */
    private val serialPatterns = listOf(ChordPattern.TWELVE_TONE_ROW, ChordPattern.TOTAL_SERIALISM)

    /** 화음 바꾸기와 보이싱, 치는 방식을 모두 짝지으면 너무 많아, 하나만 고른 것과 몇 가지 화음에서 둘씩 짝지은 것을 본다. */
    private val variedSamples: List<ChordSample> = (POSSIBLE_PROGRESSIONS + sixChords.flatMap { listOf(it.uneven, it.cutShort, it.slashed) }).flatMap {
        progression ->
        (changes + ChordVoicing.entries + ChordBassLine.entries).map { ChordSample.Varied(progression, ChordVariation() + it) }
    } + (POSSIBLE_PROGRESSIONS.filterIndexed { index, _ -> index % 13 == 1 } + sixChords.take(2).map { it.uneven }).flatMap { progression ->
        val fast = ChordVariation(tempo = ChordTempo.FAST)
        (changes + ChordVoicing.entries).flatMap { technique ->
            (ChordPattern.entries + ChordVoicing.entries + ChordBassLine.entries)
                .map { ChordSample.Varied(progression, fast + it + technique) }
        }
    }

    /** 치는 방식마다 하나씩, 한 곡으로 펼친 것. 모양은 돌아가며 고른다. 150 BPM 을 넘는 곡에서는 여음이 겹쳐 신스가 끊는다. */
    private val arranged: List<ChordSample> = ChordPattern.entries.mapIndexed { index, pattern ->
        val theme = SongTheme.entries[index % SongTheme.entries.size]
        val song = theme.songOver(theme.flows.first().progression, placement = null)
            .run { copy(variation = variation.copy(pattern = pattern, tempo = ChordTempo.FAST)) }
        arrange(song, SongForm.entries[index % SongForm.entries.size], recommendContrasts(song, theme.feeling), placement = null)
    }

    private val ChordPerformance.layers: List<MelodyNoteLayer> get() = score.layers.filterIsInstance<MelodyNoteLayer>()
    private val ChordPerformance.notes: List<MelodyNote> get() = layers.flatMap { it.notes }

    private val ChordSample.Plain.pitchClasses: List<Set<Int>>
        get() = when (this) {
            is ChordSample.Single -> listOf(chord.pitchClasses)
            is ChordSample.Connected -> connection.example.map { chord -> chord.map { it.midi % 12 }.toSet() }
            is ChordSample.Linked -> progression.chords.map { it.pitchClasses }
        }

    /** 곡 없이 칠 때와 3박 곡의 멜로디 아래에서 칠 때. 4박 곡에서는 그대로 치는 화음의 길이만 곡 없이 칠 때와 다르다. */
    private val placements = listOf(null, songAbove(67, beatsPerBar = 3).atStart())

    private fun <S : ChordSample> forEachPerformance(
        samples: List<S>,
        patterns: List<ChordPattern>,
        check: (name: String, sample: S, performance: ChordPerformance) -> Unit,
    ) = placements.forEach { placement ->
        samples.forEach { sample ->
            patterns.forEach {
                val name = "${placement?.score?.beatsPerBar}박 곡 $sample $it"
                check(name, sample, performChords(sample, it, MelodyInstrument.LEAD, placement = placement))
            }
        }
    }

    /** 화음 하나와 잇는 방법의 예는 한꺼번에 누르는 것으로만 들어 본다. */
    private fun forEachPossiblePerformance(check: (name: String, performance: ChordPerformance) -> Unit) {
        forEachPerformance(shapes, listOf(ChordPattern.BLOCK)) { name, _, performance -> check(name, performance) }
        forEachPerformance(linked + uneven + cutShort, ChordPattern.entries) { name, _, performance -> check(name, performance) }
        forEachPerformance(variedSamples + arranged, listOf(ChordPattern.BLOCK)) { name, _, performance -> check(name, performance) }
    }

    @Test
    fun `어떻게 쳐도 여음까지 합쳐 신스가 한 레이어에서 한꺼번에 낼 수 있는 소리 수를 넘지 않는다`() {
        val voicesByReleaseMs = listOf(
            MelodyInstrument.entries.mapNotNull { it.patch?.releaseMs }.max().toLong() to ChipSynth.VOICE_COUNT,
            (BassGuitarVoice.TAIL_SECONDS * 1000).toLong() to BlockSynth.VOICE_COUNT,
        )
        forEachPossiblePerformance { name, performance ->
            voicesByReleaseMs.forEach { (releaseMs, voiceCount) ->
                val release = performance.score.tickAt(releaseMs)
                performance.layers.forEach { layer ->
                    val changesInCount = layer.notes.flatMap { listOf(it.startTick to 1, it.endTick + release to -1) }
                        .sortedWith(compareBy({ it.first }, { it.second }))
                    val mostAtOnce = changesInCount.runningFold(0) { count, (_, change) -> count + change }.max()

                    assertTrue("$name ${layer.instrument}: $mostAtOnce", mostAtOnce <= voiceCount)
                }
            }
        }
    }

    @Test
    fun `어떻게 쳐도 모든 음이 건반 안에서 소리를 낸다`() = forEachPossiblePerformance { name, performance ->
        performance.notes.forEach { note ->
            assertTrue("$name $note", note.midi in LOWEST_KEY..HIGHEST_KEY && note.lengthTick > 0 && note.velocity in 1..127)
        }
    }

    @Test
    fun `어떻게 쳐도 한 건반을 같은 때에 두 번 누르지 않는다`() = forEachPossiblePerformance { name, performance ->
        performance.layers.forEach { layer ->
            val strikes = layer.notes.map { it.startTick to it.midi }
            assertEquals("$name ${layer.instrument}", strikes.distinct(), strikes)
        }
    }

    @Test
    fun `이은 화음은 고른 악기와 베이스가 나눠 치고, 화음 하나의 모양을 들어 볼 때는 고른 악기만 친다`() {
        (POSSIBLE_PROGRESSIONS + sixChords.map { it.slashed }).forEach { progression ->
            val layers = performChords(ChordSample.Linked(progression), ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD).layers

            assertEquals("$progression", listOf(MelodyInstrument.SOFT_LEAD, MelodyInstrument.BASS), layers.map { it.instrument })
            assertEquals("$progression", progression.chords.map { it.bass.pitchClass }, layers[1].notes.map { it.midi % 12 })
        }
        shapes.forEach { sample ->
            val layers = performChords(sample, ChordPattern.BLOCK, MelodyInstrument.SOFT_LEAD).layers

            assertEquals("$sample", listOf(MelodyInstrument.SOFT_LEAD), layers.map { it.instrument })
        }
    }

    @Test
    fun `피아노 화음의 베이스는 베이스 기타로, 8비트 화음의 베이스는 8비트 베이스로 친다`() {
        MelodyInstrument.entries.filterNot { it.isDrums || it.isBass }.forEach { instrument ->
            val bass = performChords(linked.first(), ChordPattern.BLOCK, instrument).layers[1].instrument

            assertEquals("$instrument", if (instrument == MelodyInstrument.PIANO) MelodyInstrument.BASS_GUITAR else MelodyInstrument.BASS, bass)
        }
    }

    @Test
    fun `화음을 고르고 이을 때는 화음의 음을 빠뜨리지도 더하지도 않고 들려준다`() =
        forEachPerformance(shapes + linked, listOf(ChordPattern.BLOCK)) { name, sample, performance ->
            val heard = performance.notes.groupBy({ performance.chordIndexAt(performance.score.msOf(it.startTick)) }, { it.midi % 12 })

            sample.pitchClasses.forEachIndexed { index, chord -> assertEquals(name, chord, heard[index]?.toSet()) }
        }

    @Test
    fun `한 칸을 나눠 쓰는 두 화음은 저마다 제 차례에 제 음만 울린다`() =
        forEachPerformance(uneven + cutShort, FAITHFUL_PATTERNS) { name, sample, performance ->
            val heard = performance.notes.groupBy({ performance.chordIndexAt(performance.score.msOf(it.startTick)) }, { it.midi % 12 })

            sample.pitchClasses.forEachIndexed { index, chord ->
                assertTrue("$name $index ${heard[index]}", heard[index].orEmpty().isNotEmpty() && chord.containsAll(heard.getValue(index)))
            }
        }

    @Test
    fun `그대로 치는 화음은 아무리 길어도 한 번만 눌러 다음 화음까지 끌고 간다`() =
        forEachPerformance(uneven + cutShort, listOf(ChordPattern.BLOCK)) { name, sample, performance ->
            val section = performance.score.chordSections.single()
            val starts = section.cues.map { it.startTick }

            assertEquals(name, sample.pitchClasses.indices.toList(), section.cues.map { it.chordIndex })
            performance.notes.forEach { note ->
                val end = starts.firstOrNull { it > note.startTick } ?: section.lengthTick
                assertTrue("$name $note", note.startTick in starts && note.endTick == end - RELEASE)
            }
        }

    @Test
    fun `끝 화음을 줄이면 거꾸로 치거나 되풀이해도 그 화음만 울릴 때마다 짧아지고, 그 뒤가 당겨진다`() = sixChords.forEach { progression ->
        placements.forEach { placement ->
            (ChordPattern.entries - serialPatterns).forEach { pattern ->
                val (whole, cut) = listOf(progression, progression.cutShort).map {
                    performChords(ChordSample.Linked(it), pattern, MelodyInstrument.LEAD, placement = placement)
                }
                val name = "$pattern $progression"
                val end = cut.score.chordSections.single().lengthTick

                assertEquals(name, whole.cues.map { it.chordIndex }, cut.cues.map { it.chordIndex })
                whole.lengths.zip(cut.lengths).zip(whole.cues) { (before, after), cue ->
                    if (cue.chordIndex == progression.links.lastIndex) assertTrue(name, after in 1 until before) else assertEquals(name, before, after)
                }
                assertTrue(name, cut.notes.all { it.endTick <= end } && cut.notes.any { it.startTick >= cut.cues.last().startTick })
            }
        }
    }

    /** 화음마다 울리기 시작해 다음 화음으로 넘어갈 때까지. */
    private val ChordPerformance.lengths: List<Int>
        get() = (cues.map { it.startTick } + score.chordSections.single().lengthTick).zipWithNext { start, end -> end - start }

    @Test
    fun `일곱으로 세는 곡에서는 한 칸을 나눠 쓰는 두 화음도 마디 선에서 바뀐다`() {
        val placement = MelodyScore(beatsPerBar = 7).atStart()
        val performance = performChords(uneven.first(), ChordPattern.BLOCK, MelodyInstrument.LEAD, placement = placement)

        performance.cues.forEach { assertEquals("$it", 0, it.startTick % performance.score.ticksPerBar) }
    }

    @Test
    fun `음을 줄 세우는 방식이 아니면 이은 화음을 빠짐없이 짚고, 다음 화음으로 넘어가면 앞 화음의 음은 그쳐 있다`() =
        forEachPerformance(linked + uneven + cutShort, ChordPattern.entries - serialPatterns) { name, sample, performance ->
            assertEquals(name, sample.pitchClasses.indices.toSet(), performance.cues.map { it.chordIndex }.toSet())
            val pattern = performance.score.chordSections.single().song.variation.pattern
            performance.notes.forEach { note ->
                // 당겨 친 음은 다음 화음의 것이라 그 화음과 함께 그친다.
                val lead = if (pattern == ChordPattern.ANTICIPATION && note.startTick % BEAT != 0) EIGHTH else 0
                val next = performance.cues.firstOrNull { it.startTick > note.startTick + lead }
                assertTrue("$name $note $next", next == null || note.endTick <= next.startTick)
            }
        }

    @Test
    fun `어떻게 쳐도 화음은 박에 맞춰 끝난다 - 가락은 박을 채워 부르므로 그러지 않으면 화음의 끝을 넘는다`() =
        forEachPerformance(linked + uneven, ChordPattern.entries) { name, _, performance ->
            assertEquals(name, 0, performance.score.chordSections.single().lengthTick % BEAT)
        }

    @Test
    fun `화음마다 길이가 달라도 칸의 수가 같으면 모두 합친 길이는 같다`() = sixChords.forEach { progression ->
        (ChordPattern.entries - serialPatterns + changes).forEach { technique ->
            val (even, uneven) = listOf(progression, progression.uneven).map {
                val sample = ChordSample.Varied(it, ChordVariation() + technique)
                voicedProgressionOf(sample).playedBy(sample.variation).phrase.endTick
            }

            assertEquals("$technique", even, uneven)
        }
    }

    @Test
    fun `화음마다의 길이는 그 화음이 울리기 시작해 다음 화음으로 넘어갈 때까지고, 음을 줄 세우는 방식에는 없다`() =
        placements.forEach { placement ->
            sixChords.flatMap { listOf(it, it.uneven) }.forEach { progression ->
                ChordPattern.entries.forEach { pattern ->
                    val sample = ChordSample.Varied(progression, ChordVariation(pattern = pattern))
                    val performance = performChords(sample, pattern, MelodyInstrument.LEAD, placement = placement)
                    val cues = performance.cues

                    progression.links.indices.forEach { index ->
                        val name = "$pattern $index $progression"
                        val entry = cues.firstOrNull { it.chordIndex == index }
                        val exit = cues.dropWhile { it != entry }.firstOrNull { it.chordIndex != index }
                        if (pattern in serialPatterns) {
                            assertNull(name, sample.beatsOf(index, placement))
                        } else if (exit != null) {
                            val length = exit.startTick - checkNotNull(entry).startTick
                            assertEquals(name, performance.score.beatsIn(length), sample.beatsOf(index, placement))
                        }
                    }
                }
            }
        }

    @Test
    fun `울리는 화음은 시간 순서로 짚는다`() = forEachPossiblePerformance { name, performance ->
        assertEquals(name, performance.cues.sortedBy { it.startTick }, performance.cues)
    }

    @Test
    fun `제 박자가 있는 방식은 그 박자의 악보가 되고, 나머지는 곡의 박자를 따른다`() = EMPTY_SONGS.forEach { song ->
        ChordPattern.entries.forEach { pattern ->
            val performance =
                performChords(ChordSample.Single(ChordKind.MAJOR), pattern, MelodyInstrument.LEAD, placement = song.atStart())

            assertEquals("$pattern", pattern.beatsPerBar ?: song.beatsPerBar, performance.score.beatsPerBar)
        }
    }

    @Test
    fun `세기를 바꿔도 멜로디까지 치는 음과 때는 그대로고, 여리게 치면 모든 음이 여려진다`() {
        val sample = SongTheme.entries.first().let { it.songOver(it.flows.first().progression, placement = null) }
        ChordPattern.entries.forEach { pattern ->
            val (soft, normal, loud) = listOf(ChordDynamics.SOFT, ChordDynamics.NORMAL, ChordDynamics.LOUD).map { dynamics ->
                val varied = sample.copy(variation = ChordVariation(pattern = pattern, dynamics = dynamics))
                performChords(varied, ChordPattern.BLOCK, MelodyInstrument.LEAD, Random(seed = 1)).notes
            }

            listOf(soft, loud).forEach { changed ->
                assertEquals("$pattern", normal.map { it.copy(velocity = 0) }, changed.map { it.copy(velocity = 0) })
            }
            soft.zip(normal).forEach { (soft, normal) -> assertTrue("$pattern $normal", soft.velocity in 1 until normal.velocity) }
            loud.zip(normal).forEach { (loud, normal) -> assertTrue("$pattern $normal", loud.velocity in normal.velocity..127) }
        }
    }

    @Test
    fun `우연에 맡기는 방식은 칠 때마다 다르다`() {
        val sample = ChordSample.Linked(POSSIBLE_PROGRESSIONS[1])
        listOf(ChordPattern.ALEATORIC, ChordPattern.STOCHASTIC).forEach { pattern ->
            assertEquals("$pattern", 5, List(5) { performChords(sample, pattern, MelodyInstrument.LEAD) }.distinct().size)
        }
    }

    @Test
    fun `서로 똑같이 들리는 방식이 없다`() = placements.forEach { placement ->
        val sample = ChordSample.Linked(POSSIBLE_PROGRESSIONS[1])
        val patternsByNotes = ChordPattern.entries.groupBy {
            performChords(sample, it, MelodyInstrument.LEAD, placement = placement).notes.toSet()
        }

        assertTrue("${patternsByNotes.values.filter { it.size > 1 }}", patternsByNotes.size == ChordPattern.entries.size)
    }
}
