package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordEra
import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordGenre
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.MAJOR_SCALES
import com.kintmin.musictheory.PitchLetter
import com.kintmin.musictheory.PitchName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class NextChordRecommenderTest {

    private val Chord.key get() = root.pitchClass to kind

    private fun nextsOf(first: ChordKind): List<LinkedChord> = recommendNextChords(ChordProgression(first))

    /** [chord] 를 펼친 멜로디. */
    private fun melodyOf(chord: Chord) = chord.pitchClasses.associateWith { 1 }.let { HeardMelody(under = it, whole = it) }

    @Test
    fun `어떤 화음에서 시작해 아무렇게나 이어도 새로 갈 곳이 늘 있다`() {
        val random = Random(seed = 1)
        ChordKind.entries.forEach { first ->
            var progression = ChordProgression(first)
            repeat(10) {
                val last = progression.links.last().chord
                val nexts = recommendNextChords(progression)

                assertTrue("$progression", nexts.isNotEmpty())
                assertTrue("$progression", nexts.none { it.chord.key == last.key })
                assertEquals("$progression", nexts.distinctBy { it.chord.key }, nexts)
                progression += nexts.random(random)
            }
        }
    }

    @Test
    fun `어떤 화음에서 시작해 무엇을 골라 이어도 느낌과 시대, 장르마다 갈 곳이 늘 있다`() {
        val random = Random(seed = 1)
        val choices = ChordFeeling.entries.map { it to null } + (ChordEra.entries + ChordGenre.entries).map { null to it }
        ChordKind.entries.forEach { first ->
            var progression = ChordProgression(first)
            repeat(10) {
                val nexts = recommendNextChords(progression)
                val matchings = choices.map { (feeling, style) -> nexts.arrangedFor(feeling, style).matching }

                choices.zip(matchings).forEach { (choice, matching) -> assertTrue("$progression $choice", matching.isNotEmpty()) }
                progression += matchings.random(random).random(random)
            }
        }
    }

    @Test
    fun `장3화음과 단3화음 다음에는 이름 붙은 길만으로 어느 느낌으로든 이을 수 있다`() {
        listOf(ChordKind.MAJOR, ChordKind.MINOR).forEach { first ->
            val feelings = nextsOf(first).filter { it.move != null }.flatMap { it.impression.feelings }.toSet()

            assertEquals("$first", ChordFeeling.entries.toSet(), feelings)
        }
    }

    @Test
    fun `고른 느낌과 장르에 모두 맞는 화음을 앞에 놓고 이름 붙은 길은 감추지 않는다`() {
        val nexts = nextsOf(ChordKind.MAJOR)

        val (matching, others) = nexts.arrangedFor(ChordFeeling.COZY, ChordGenre.JAZZ)

        assertTrue(matching.isNotEmpty())
        assertTrue(matching.all { ChordFeeling.COZY in it.impression.feelings && ChordGenre.JAZZ in it.styles })
        assertEquals(nexts.filter { it.move != null && it !in matching }, others)
    }

    @Test
    fun `아무것도 고르지 않으면 이름 붙은 길만 권한다`() {
        val nexts = nextsOf(ChordKind.MAJOR)

        val (matching, others) = nexts.arrangedFor(feeling = null, style = null)

        assertEquals(nexts.filter { it.move != null }, matching)
        assertEquals(emptyList<LinkedChord>(), others)
    }

    @Test
    fun `느낌을 고르지 않으면 다른 느낌으로 넘어간 뒤에도 첫 화음의 느낌을 따른다`() {
        val dream = ChordProgression(ChordKind.DREAM)
        val away = dream + nextsOf(ChordKind.DREAM).first { it.chord.kind == ChordKind.MAJOR }

        assertEquals(ChordKind.DREAM.impression.feelings.first(), away.leadingFeeling)
    }

    @Test
    fun `맨 3화음과 풀리려는 화음에서 시작하면 한 느낌으로 좁히지 않는다`() {
        listOf(
            ChordKind.MAJOR, ChordKind.MINOR, ChordKind.DOMINANT_7, ChordKind.DIMINISHED, ChordKind.AUGMENTED, ChordKind.SUS_4,
        ).forEach { assertNull("$it", ChordProgression(it).leadingFeeling) }
    }

    @Test
    fun `3화음은 닿는 길마다 느낌이 다르고 장단을 가를 수 없는 화음은 어느 길로 닿아도 제 느낌이다`() {
        val triads = nextsOf(ChordKind.MAJOR).filter { it.chord.kind == ChordKind.MINOR }
        assertTrue(triads.distinctBy { it.impression }.size > 1)

        val dreams = nextsOf(ChordKind.DREAM).filter { it.chord.kind == ChordKind.DREAM }
        assertTrue(dreams.distinctBy { it.move }.size > 1)
        dreams.forEach { assertEquals("$it", ChordKind.DREAM.impression, it.impression) }
    }

    @Test
    fun `처음 화음과 쌓은 방식이 같은 화음을 먼저 권한다`() {
        ChordKind.entries.forEach { first ->
            val isSameStack = nextsOf(first).map { it.chord.kind.stack == first.stack }

            assertEquals("$first", isSameStack.sortedDescending(), isSameStack)
        }
    }

    @Test
    fun `이름 붙은 길이 없는 화음은 종류마다 한 자리로만 권한다`() {
        ChordKind.entries.forEach { first ->
            val kinds = nextsOf(first).filter { it.move == null }.map { it.chord.kind }

            assertEquals("$first", kinds.distinct(), kinds)
        }
    }

    @Test
    fun `장단을 가를 수 없는 화음은 앞 화음과 같은 조에 드는 자리가 있으면 그 자리로 권한다`() {
        val previous = ChordProgression(ChordKind.MAJOR).chords.last()
        nextsOf(ChordKind.MAJOR).map { it.chord }.filter { it.kind.quality == null }.forEach { chord ->
            val isPossible = PitchName.COMMON.any { Chord(it, chord.kind).sharesScaleWith(previous) }

            assertEquals("$chord", isPossible, chord.sharesScaleWith(previous))
        }
    }

    @Test
    fun `지금 화음에서 음만 빼거나 더한 것은 다음 화음으로 권하지 않는다`() {
        ChordKind.entries.map { ChordProgression(it).links.last().chord }.forEach { previous ->
            nextsOf(previous.kind).filter { it.move == null }.map { it.chord }.forEach { next ->
                val isThinned = previous.pitchClasses.containsAll(next.pitchClasses)
                val isStacked = next.root == previous.root && next.pitchClasses.containsAll(previous.pitchClasses)

                assertFalse("$previous $next", isThinned || isStacked)
            }
        }
    }

    @Test
    fun `추천을 따라 이은 화음은 화음만 나열해도 같은 길로 읽힌다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        recommendNextChords(home).map { home + it }.forEach { followed ->
            assertEquals(followed, progressionOf(followed.chords))
            assertEquals(followed.links.drop(1), progressionOf(followed.chords.drop(1), preceding = home.chords).links)
        }
    }

    @Test
    fun `다른 앞 화음에 다시 이어도 화음과 조는 그대로다`() {
        val flow = ThemeFlow.entries.first().progression
        val preceding = ChordProgression(ChordKind.MAJOR).chords

        val moved = flow.after(preceding)

        assertEquals(preceding + flow.chords, moved.allChords)
        assertEquals(flow.tonality, moved.tonality)
    }

    @Test
    fun `이은 화음을 통째로 옮기면 권하는 화음도 같은 거리만큼 옮겨진다`() = ChordKind.entries.forEach { first ->
        val expected = nextsOf(first).map { it.chord.key }
        PitchName.COMMON.forEach { root ->
            val moved = recommendNextChords(ChordProgression(first).startingOn(root)).map { it.chord }

            assertEquals("$root $first", expected, moved.map { (it.root.pitchClass - root.pitchClass).mod(12) to it.kind })
        }
    }

    @Test
    fun `만들던 곡의 앞 화음 뒤에는 그 화음을 골라 이을 때와 같은 화음을 권한다`() = ChordKind.entries.forEach { first ->
        val chosen = ChordProgression(first)
        val heard = ChordProgression(links = emptyList(), preceding = chosen.chords)

        assertEquals("$first", recommendNextChords(chosen), recommendNextChords(heard))
        assertEquals("$first", chosen.leadingFeeling, heard.leadingFeeling)
    }

    @Test
    fun `멜로디에 부딪치는 화음은 뒤로 미룰 뿐 감추지 않는다`() {
        val nexts = recommendNextChords(ChordProgression(ChordKind.MAJOR), melodyOf(Chord(PitchName.COMMON[5], ChordKind.MAJOR)))

        val isSuiting = nexts.map { it.chord.suits(melodyOf(Chord(PitchName.COMMON[5], ChordKind.MAJOR))) }
        assertEquals(isSuiting.sortedDescending(), isSuiting)
        assertTrue(nexts.map { it.chord.key }.containsAll(nextsOf(ChordKind.MAJOR).filter { it.move != null }.map { it.chord.key }))
    }

    @Test
    fun `멜로디에 어울리는 3화음은 이름 붙은 길이 없어도 권하되 앞 화음은 다시 권하지 않는다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        val triads = PitchName.COMMON.flatMap { root -> listOf(ChordKind.MAJOR, ChordKind.MINOR).map { Chord(root, it) } }

        triads.forEach { triad ->
            val melody = melodyOf(triad)
            val keys = recommendNextChords(home, melody).arrangedFor(feeling = null, style = null, melody).matching.map { it.chord.key }

            assertEquals("$triad", triad.key != home.chords.single().key, triad.key in keys)
        }
    }

    @Test
    fun `어느 조에도 들지 않는 종류도 함께 들리는 멜로디를 담는 자리에 놓는다`() {
        val g = ChordProgression(Chord(PitchName(PitchLetter.G), ChordKind.MAJOR))
        val melody = HeardMelody(under = mapOf(0 to 1, 4 to 1), whole = MAJOR_SCALES.first().associateWith { 1 })

        val augmented = recommendNextChords(g, melody).first { it.chord.kind == ChordKind.AUGMENTED }.chord

        assertTrue("$augmented", augmented.pitchClasses.containsAll(melody.under.keys))
    }

    @Test
    fun `재즈와 팝의 대표 진행은 아무것도 고르지 않아도 권하는 화음만 따라 색만 바꿔 가며 끝까지 이을 수 있다`() {
        val missing = FAMOUS_PROGRESSIONS.flatMap { (name, symbols) ->
            val chords = symbols.split(' ').map(::chordOf)
            (1 until chords.size).filterNot { index ->
                val (matching) = recommendNextChords(progressionOf(chords.take(index))).arrangedFor(feeling = null, style = null)
                matching.any { link -> link.chord.recolored.any { it.isEnharmonicWith(chords[index]) } }
            }.map { index -> "$name: ${symbols.split(' ').subList(index - 1, index + 1)}" }
        }

        assertEquals(emptyList<String>(), missing)
    }

    @Test
    fun `떠난 뒤에는 처음 화음으로 돌아가는 길을 맨 먼저 권한다`() {
        val home = ChordProgression(ChordKind.MAJOR)
        recommendNextChords(home).forEach { away ->
            assertEquals("$away", home.links.first().chord.key, recommendNextChords(home + away).first().chord.key)
        }
    }
}

/** 이름이 붙었거나 교본과 해설이 예로 드는 진행. */
private val FAMOUS_PROGRESSIONS = listOf(
    "머니 코드" to "C G Am F",
    "두왑" to "C Am F G",
    "캐논" to "C G Am Em F C F G",
    "왕도 진행" to "FM7 G7 Em7 Am7",
    "왕도 진행의 변형" to "FM7 Fm7 Em7 Am7",
    "Just the Two of Us" to "FM7 E7 Am7 Gm7 C7 FM7",
    "Creep" to "C E F Fm C",
    "4도에서 한 계단씩 내려오기" to "F Em Dm C",
    "1도에서 한 계단씩 올라가기" to "C Dm Em F G",
    "안달루시아 종지" to "Am G F E",
    "폴리아" to "Am E Am G C G Am E",
    "반음계적으로 내려가는 5-6" to "C G Bb F",
    "단조에서 빌려 온 록" to "C Eb F C Ab Bb C",
    "블루스에서 온 맺음" to "C C7 F Fm C G F C",
    "나란한 단조의 딸림화음" to "C G E Am",
    "장조의 라인 클리셰" to "C CM7 C7 F",
    "단조의 라인 클리셰" to "Am AmM7 Am7 Am6",
    "계류화음" to "C Csus4 C F G7sus4 C Gsus4 G",
    "올라가는 경과 감7화음" to "F F#dim7 G G#dim7 Am",
    "2-5-1" to "Dm7 G7sus4 G7 CM7",
    "단조의 2-5-1" to "Cm7 Fm7 Dm7b5 G7 Cm7",
    "트라이톤 대리" to "CM7 Dm7 Db7 CM7",
    "백도어" to "CM7 FM7 Fm7 Bb7 CM7",
    "턴어라운드" to "C A7 Dm7 G7 C Am7 Ab7 G7",
    "감7화음 턴어라운드" to "C C#dim7 Dm7 D#dim7 Em7 Ebdim7 Dm7 G7 C Ebdim7 Dm7",
    "태드 대머런 턴어라운드" to "CM7 Eb7 AbM7 Db7 CM7",
    "래그타임" to "C E7 A7 D7 G7 C",
    "리듬 체인지" to "C Am7 Dm7 G7 C C7 F Fm C Bm7 E7 Em7 A7 Am7 D7 Dm7 G7 C",
    "버드 체인지" to "CM7 Bm7b5 E7 Am7 D7 Gm7 C7 F7 Fm7 Bb7 Em7 A7 Ebm7 Ab7 Dm7 G7 CM7 A7 Dm7 G7",
    "재즈 블루스" to "C7 F7 C7 Gm7 C7 F7 F#dim7 C7 A7 Dm7 G7 C7 A7 Dm7 G7",
    "마이너 블루스" to "Cm7 Fm7 Cm7 Ab7 G7 Cm7",
    "콜트레인 체인지" to "CM7 Eb7 AbM7 B7 EM7 G7 CM7",
    "Autumn Leaves" to "Am7 D7 GM7 CM7 F#m7b5 B7 Em",
    "Night and Day" to "F#m7b5 Fm7 Em7 Ebdim7 Dm7 G7 CM7",
    "속소리와 베이스가 내려오는 2-5-1" to "Fm7 Fm6 Em7 Ebdim7 Dm7 G7 CM7 C6",
    "Take the A Train" to "C D7 Dm7 G7 C",
    "The Girl from Ipanema" to "FM7 G7 Gm7 Gb7 FM7",
    "Satin Doll" to "Dm7 G7 Dm7 G7 Em7 A7 Em7 A7 Am7 D7 Abm7 Db7 CM7",
    "Misty" to "CM7 Gm7 C7 FM7 Fm7 Bb7 CM7 Am7 Dm7 G7",
    "Corcovado" to "Am6 Abdim7 Gm7 C7 FM7 Fm7 Bb7 Em7 A7 Dm7 G7 CM7",
)

private val KINDS_BY_SUFFIX = mapOf(
    "" to ChordKind.MAJOR, "M7" to ChordKind.MAJOR_7, "6" to ChordKind.MAJOR_6, "7" to ChordKind.DOMINANT_7,
    "m" to ChordKind.MINOR, "m7" to ChordKind.MINOR_7, "m6" to ChordKind.MINOR_6, "mM7" to ChordKind.MINOR_MAJOR_7,
    "m7b5" to ChordKind.HALF_DIMINISHED_7, "dim7" to ChordKind.DIMINISHED_7,
    "sus4" to ChordKind.SUS_4, "7sus4" to ChordKind.DOMINANT_7_SUS_4,
)

private fun chordOf(symbol: String): Chord {
    val accidental = mapOf('#' to 1, 'b' to -1)[symbol.getOrNull(1)] ?: 0
    val suffix = symbol.drop(if (accidental == 0) 1 else 2)
    return Chord(PitchName(PitchLetter.valueOf(symbol.take(1)), accidental), KINDS_BY_SUFFIX.getValue(suffix))
}
