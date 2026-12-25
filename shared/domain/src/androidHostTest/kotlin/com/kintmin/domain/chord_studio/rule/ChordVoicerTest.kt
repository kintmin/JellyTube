package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.ChordVoicing
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.domain.melody_studio.rule.ChipSynth
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.isMuddy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ChordVoicerTest {

    @Test
    fun `베이스가 근음을 짚지 않아도 위에서 근음과 3도가 들리고, 낮은 데서 뭉개지지 않는다`() {
        val slashes = PitchName.COMMON.flatMap { root ->
            ChordKind.entries.flatMap { kind -> (kind.bassIntervals - Interval.UNISON).map { Chord(root, kind, it).simplest } }
        }
        listOf(null, songAbove(67).atStart()).forEach { placement ->
            ChordVoicing.entries.filter { it != ChordVoicing.FOURTHS && it != ChordVoicing.CLUSTER }.forEach { voicing ->
                slashes.forEach { slash ->
                    val sample = ChordSample.Varied(ChordProgression(slash), ChordVariation(voicing = voicing))
                    val keys = voicedProgressionOf(sample, placement).chords.single().keys
                    val heard = keys.all.map { (it - slash.root.pitchClass).mod(12) }
                    val third = slash.kind.pitchClasses.firstOrNull { it in 3..4 }

                    assertEquals("$voicing $slash", slash.bass.pitchClass, keys.bass % 12)
                    assertTrue("$voicing $slash ${keys.all}", keys.upper.any { (it - slash.root.pitchClass).mod(12) == 0 })
                    assertTrue("$voicing $slash ${keys.all}", third == null || third in heard)
                    assertTrue("$voicing $slash ${keys.all}", isClear(keys.bass, keys.upper))
                }
            }
        }
    }

    /** 모든 종류의 화음에서 추천을 따라 한 번 이은 것을 열두 음 모두에서. 길게 이은 것은 [POSSIBLE_PROGRESSIONS] 에 있다. */
    private val progressions = POSSIBLE_PROGRESSIONS + ChordKind.entries.flatMap { first ->
        val start = ChordProgression(first)
        PitchName.COMMON.map { (start + recommendNextChords(start).first()).startingOn(it) }
    }

    /** 곡 없이 이을 때와, 멜로디가 높고 낮은 곡에 붙일 때. */
    private val placements = listOf(null) + listOf(74, 67, 60).map { songAbove(it).atStart() }

    private fun voicesOf(progression: ChordProgression, voicing: ChordVoicing = ChordVoicing.CLOSE, placement: ChordPlacement? = null) =
        voicedProgressionOf(ChordSample.Varied(progression, ChordVariation(voicing = voicing)), placement).chords

    private fun forEachVoicedChord(
        voicings: List<ChordVoicing> = ChordVoicing.entries,
        check: (name: String, chord: Chord, voices: ChordVoices) -> Unit,
    ) = placements.forEach { placement ->
        voicings.forEach { voicing ->
            progressions.forEach { progression ->
                progression.chords.zip(voicesOf(progression, voicing, placement)).forEach { (chord, voices) ->
                    check("${placement?.melodyBottom} $voicing $chord ${voices.keys.all}", chord, voices)
                }
            }
        }
    }

    private fun shapeOf(chord: Chord): List<Int> = chord.kind.voicing.map { it.semitones }

    @Test
    fun `어떻게 놓아도 건반 안에서 베이스는 근음을 짚고, 나머지는 그 위에서 악기 하나가 낼 수 있는 만큼만 울린다`() =
        forEachVoicedChord { name, chord, voices ->
            assertEquals(name, chord.root.pitchClass, voices.bass % 12)
            assertTrue(name, voices.bass >= LOWEST_KEY && voices.bass < voices.upper.first() && voices.top <= HIGHEST_KEY)
            assertTrue(name, voices.upper.size <= ChipSynth.VOICE_COUNT)
        }

    @Test
    fun `어떻게 놓아도 낮은 데서 뭉개지는 간격이 없다`() = forEachVoicedChord { name, _, voices ->
        assertTrue(name, voices.keys.all.zipWithNext().none { (low, high) -> isMuddy(low, high) })
    }

    /** 모양이 정해진 화음은 통째로 띄울 뿐이라 베이스까지 함께 본다. */
    @Test
    fun `보이싱을 고르지 않으면 베이스를 빼고 들어도 화음의 음이 모두 있고, 없는 음은 더하지 않는다`() =
        forEachVoicedChord(listOf(ChordVoicing.CLOSE)) { name, chord, voices ->
            val heard = if (chord.kind.isDefinedByShape) voices.keys.all else voices.upper
            assertEquals(name, chord.pitchClasses, heard.map { it % 12 }.toSet())
        }

    @Test
    fun `모양이 곧 그 화음인 것은 어떤 보이싱에서도 벌리거나 덜어 내지 않고 베이스에서 통째로 띄우기만 한다`() =
        forEachVoicedChord { name, chord, voices ->
            if (!chord.kind.isDefinedByShape) return@forEachVoicedChord
            val aboveBass = voices.upper.map { it - voices.bass }
            val ways = listOf(shapeOf(chord).drop(1)) + listOf(12, 24).map { octaves -> shapeOf(chord).map { it + octaves } }

            assertTrue(name, aboveBass in ways)
        }

    @Test
    fun `화음을 더 이어도 앞 화음의 소리는 그대로다`() = ChordVoicing.entries.forEach { voicing ->
        POSSIBLE_PROGRESSIONS.forEach { progression ->
            val whole = voicesOf(progression, voicing).map { it.keys.all }

            whole.indices.forEach { last ->
                val shorter = voicesOf(progression.take(last + 1), voicing).map { it.keys.all }
                assertEquals("$voicing $progression", whole.take(last + 1), shorter)
            }
        }
    }

    /** 앞 화음에서 가까운 데로 옮겨 앉으므로 바로 뒤는 달라질 수 있다. */
    @Test
    fun `가운데에 화음을 끼워도 뒤 화음은 대부분 제자리에서 울린다`() {
        val stays = POSSIBLE_PROGRESSIONS.filter { it.links.size > 3 }.flatMap { progression ->
            val split = checkNotNull(progression.splitting(1))
            val inserted = recommendReplacements(split, index = 2).firstBetween(split.chords[1], split.chords[3])
            val before = voicesOf(progression).drop(2)
            val after = voicesOf(split.replacing(2, checkNotNull(inserted).chord)).drop(3)
            before.zip(after) { voices, moved -> voices.keys.all == moved.keys.all }
        }

        assertTrue("${stays.count { it }}/${stays.size}", stays.count { it } * 2 > stays.size)
    }

    @Test
    fun `만들던 곡의 앞 화음에서 이어 치고 앞 화음은 다시 치지 않는다`() = POSSIBLE_PROGRESSIONS.map { it.chords }.filter { it.size > 1 }.forEach { chords ->
        val whole = ChordSample.Linked(progressionOf(chords))
        val following = ChordSample.Linked(progressionOf(chords.drop(1), preceding = chords.take(1)))

        assertEquals("$chords", whole.pitchesIn(placement = null).drop(1), following.pitchesIn(placement = null))
    }

    /** 모양이 정해진 화음은 옥타브로만 옮길 수 있어 뺀다. */
    private val freelyVoiced = PitchName.COMMON.flatMap { root ->
        listOf(
            listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.MAJOR, ChordKind.MAJOR),
            listOf(ChordKind.MAJOR_7, ChordKind.MINOR_9, ChordKind.MINOR_7, ChordKind.DOMINANT_7),
            listOf(ChordKind.MINOR, ChordKind.MAJOR_7, ChordKind.ADD_9, ChordKind.DOMINANT_7_SUS_4),
        ).map { kinds ->
            progressionOf(kinds.zip(listOf(0, 9, 5, 7)) { kind, step -> Chord(PitchName.COMMON[(root.pitchClass + step) % 12], kind) })
        }
    }

    @Test
    fun `맨 윗소리는 화음마다 오르내린다`() = ChordVoicing.entries.forEach { voicing ->
        freelyVoiced.map { progressionOf(it.chords + it.chords) }.forEach { progression ->
            val steps = voicesOf(progression, voicing).map { it.top }.zipWithNext { from, to -> to - from }

            assertTrue("$voicing $progression $steps", steps.any { it > 0 } && steps.any { it < 0 })
        }
    }

    @Test
    fun `보이싱을 고르지 않으면 속소리는 맨 윗소리보다 조금씩 움직인다`() {
        val moves = freelyVoiced.flatMap { voicesOf(it).zipWithNext() }
        val topDistance = moves.sumOf { (from, to) -> abs(to.top - from.top) } / moves.size.toDouble()
        val innerDistance = moves.sumOf { (from, to) -> to.inner.map { key -> from.inner.minOf { abs(it - key) } }.average() } / moves.size

        assertTrue("$innerDistance $topDistance", innerDistance < topDistance)
    }

    @Test
    fun `만들던 곡에 멜로디가 있으면 3화음과 7화음은 그 아래에 놓는다`() {
        val placement = songAbove(67).atStart()
        val kinds = listOf(
            ChordKind.MAJOR, ChordKind.MINOR, ChordKind.MAJOR_7, ChordKind.MINOR_7, ChordKind.DOMINANT_7, ChordKind.HALF_DIMINISHED_7,
        )
        PitchName.COMMON.forEach { root ->
            kinds.forEach { kind ->
                val voices = voicesOf(ChordProgression(Chord(root, kind)), placement = placement).single()

                assertTrue("$root $kind ${voices.keys.all}", voices.top < 67)
            }
        }
    }

    @Test
    fun `베이스와 화음을 이어 붙일 레이어는 멜로디가 아니라서 피하지 않는다`() {
        val low = (songAbove(48).layers.single() as MelodyNoteLayer)
        val placement = ChordPlacement(
            score = MelodyScore(layers = listOf(low, low.copy(instrument = MelodyInstrument.BASS))),
            layerIndex = 0,
            startTick = 0,
        )

        POSSIBLE_PROGRESSIONS.forEach { progression ->
            assertEquals(voicesOf(progression).map { it.keys.all }, voicesOf(progression, placement = placement).map { it.keys.all })
        }
    }

    @Test
    fun `핵심만 남기면 7화음의 베이스와 맨 윗소리 사이에는 3도와 7도만 남는다`() =
        forEachPlainChord(ChordVoicing.SHELL, listOf(ChordKind.MAJOR_7, ChordKind.MINOR_7, ChordKind.DOMINANT_7)) { name, chord, voices ->
            val (third, _, seventh) = shapeOf(chord).drop(1)

            assertEquals(name, setOf(third, seventh), voices.inner.map { (it - voices.bass) % 12 }.toSet())
        }

    @Test
    fun `넓게 띄우면 베이스 위에 5도와 10도가 놓인다`() =
        forEachPlainChord(ChordVoicing.WIDE, listOf(ChordKind.MAJOR, ChordKind.MINOR)) { name, chord, voices ->
            val (third, fifth) = shapeOf(chord).drop(1)

            assertTrue(name, voices.inner.map { it - voices.bass }.containsAll(listOf(fifth, third + 12)))
        }

    @Test
    fun `두텁게 겹치면 베이스와 맨 윗소리에 옥타브 짝이 있다`() =
        forEachPlainChord(ChordVoicing.THICK, listOf(ChordKind.MAJOR, ChordKind.MINOR_7)) { name, _, voices ->
            assertTrue(name, voices.bass + 12 in voices.upper && voices.top - 12 in voices.upper)
        }

    @Test
    fun `4도로 띄우면 속소리가 4도씩, 이웃한 음을 붙이면 2도씩 떨어진다`() = mapOf(
        ChordVoicing.FOURTHS to 5..6,
        ChordVoicing.CLUSTER to 1..3,
    ).forEach { (voicing, interval) ->
        forEachPlainChord(voicing, listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.MINOR_7, ChordKind.MAJOR_9)) { name, _, voices ->
            assertTrue(name, voices.inner.zipWithNext { low, high -> high - low }.all { it in interval })
        }
    }

    private fun forEachPlainChord(
        voicing: ChordVoicing,
        kinds: List<ChordKind>,
        check: (name: String, chord: Chord, voices: ChordVoices) -> Unit,
    ) = PitchName.COMMON.flatMap { root -> kinds.map { Chord(root, it) } }.forEach { chord ->
        val voices = voicesOf(ChordProgression(chord), voicing).single()
        check("$voicing $chord ${voices.keys.all}", chord, voices)
    }
}
