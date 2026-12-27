package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordPhrase
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ContrastFlow
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.LinkedChord.Companion.HALVES_IN_SLOT
import com.kintmin.domain.chord_studio.model.PhraseGoal
import com.kintmin.domain.chord_studio.model.SongTheme
import com.kintmin.domain.chord_studio.model.ThemeFlow
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordQuality
import com.kintmin.musictheory.Interval.Companion.MINOR_SEVENTH
import com.kintmin.musictheory.Interval.Companion.PERFECT_FOURTH
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Scale
import com.kintmin.musictheory.Tonality
import kotlin.math.abs

private const val SLOTS_IN_PHRASE = 4
private const val FLOW_COUNT = 3

/**
 * [song] 뒤에 네 칸씩 한꺼번에 이을 화음. 지나온 흐름의 뒤 절반, 곡의 처음으로 돌아가는 것, 2-5-1 로 맺는 것, 다른 흐름 순서로
 * 권한다. 흐름은 [feeling] 에 맞는 것만, 느낌이 정해지지 않았으면 테마마다 하나씩 고른다.
 */
fun recommendPhrases(song: ChordSample.Varied, feeling: ChordFeeling?, placement: ChordPlacement?): List<ChordPhrase> {
    val before = song.progression.allChords
    val averageSize = before.averageSize
    val (secondHalves, others) = song.flowsAhead(before, feeling)
        .sortedWith(
            compareBy(
                { !it.isSecondHalf },
                { -it.sharedChordCount },
                { -it.passed },
                { !it.startsAtHome },
                { -it.sharedToneCount },
                { abs(it.shape.averageSize - averageSize) },
            ),
        )
        .distinctBy { if (feeling == null) it.theme else it.shape }
        .filter { feeling == null || feeling in it.theme.feelings || it.isSecondHalf }
        .take(FLOW_COUNT)
        .map { it.phrase }
        .partition { it.goal == PhraseGoal.SECOND_HALF }
    val returning = song.openingIn(placement)?.let { ChordPhrase(it, PhraseGoal.OPENING) }
    val twoFiveOne = if (feeling == null || feeling in TWO_FIVE_ONE_FEELINGS) song.twoFiveOne() else null
    return (secondHalves + listOfNotNull(returning, twoFiveOne) + others)
        .distinctBy { phrase -> phrase.links.map { it.chord.baseFrom(tonic = 0) } }
        .map { it.copy(links = ChordProgression(it.links, preceding = before).withMoves().links) }
}

/**
 * [song] 을 한 곡으로 펼칠 때 벗어날 흐름. 테마가 있는 곡은 그 테마 안에서만 벗어나고, 없으면 [feeling] 을 따른다. 앞의 네 화음이
 * 곡에 이미 나온 것은 뒤로 미루고, 네 칸짜리 곡에는 흐름의 앞 절반만 잇는다.
 */
fun recommendContrasts(song: ChordSample.Varied, feeling: ChordFeeling?): List<ContrastFlow> {
    val before = song.progression.allChords
    val averageSize = before.averageSize
    val feelingToKeep = song.theme?.feeling ?: feeling
    return song.flowsAhead(before, feelingToKeep)
        .sortedWith(
            compareBy(
                { it.heardCount > SLOTS_IN_PHRASE / 2 },
                { -it.sharedChordCount },
                { !it.startsAtHome },
                { -it.sharedToneCount },
                { abs(it.shape.averageSize - averageSize) },
            ),
        )
        .distinctBy { if (feelingToKeep == null) it.theme else it.shape }
        .filter { feelingToKeep == null || feelingToKeep in it.theme.feelings }
        .take(FLOW_COUNT)
        .map { ContrastFlow(it.shape.flow, it.wholeAfter(song.progression)) }
}

/** 같은 테마의 흐름은 이 곡의 조로 옮기고, 그 밖에는 첫 화음에서부터 모든 조로 옮겨 본다. */
private fun ChordSample.Varied.flowsAhead(before: List<Chord>, feeling: ChordFeeling?): List<FlowAhead> {
    val theme = theme?.takeIf { feeling in it.feelings }
    val shapes = FLOW_SHAPES.filter { theme == null || it.flow.theme == theme }
    val first = before.first()
    val homeTones = first.asHome.pitchClasses
    val tonics = if (theme == null) PitchName.COMMON.map { first.root + it.aboveC } else listOf(progression.tonic)
    return tonics.flatMap { tonic ->
        val bases = before.map { it.baseFrom(tonic.pitchClass) }
        val tones = homeTones.map { (it - tonic.pitchClass).mod(SEMITONES_PER_OCTAVE) }
        shapes.map { FlowAhead(it, tonic, bases, startsAtHome = tonic.pitchClass == first.root.pitchClass, tones) }
    }
}

/** 돌아갈 처음 네 칸. 가락을 여기서 새로 부르기 시작했으면 이은 화음의 처음이고, 아니면 앞에 이어 붙인 곡의 처음이다. */
private fun ChordSample.Varied.openingIn(placement: ChordPlacement?): List<LinkedChord>? {
    val isSungAnew = tune != null && tune.opening.isEmpty()
    val before = placement?.takeUnless { isSungAnew }?.run { score.sectionsLeadingTo(startTick) }.orEmpty().map { it.song.progression }
    val preceding = (before + progression).first().preceding.takeUnless { isSungAnew }.orEmpty().map { LinkedChord(it, move = null) }
    val links = (preceding + (before + progression).flatMap { it.links }).takeSlots(SLOTS_IN_PHRASE)
    return links.takeIf { it.sumOf { link -> link.halves } == SLOTS_IN_PHRASE * HALVES_IN_SLOT }
}

/**
 * 마지막 화음을 2도로 보고 5도를 거쳐 1도에서 맺어 네 칸을 채우는 것. 단화음이 아니거나, 조를 아는 곡에서 그 조의 2도가 아니면
 * null 이다. 단화음 하나뿐이면 으뜸화음인지 2도인지 아직 모르므로 2도로도 본다.
 */
private fun ChordSample.Varied.twoFiveOne(): ChordPhrase? {
    val before = progression.allChords
    val second = before.last()
    val halvesLeft = SLOTS_IN_PHRASE * HALVES_IN_SLOT - progression.links.sumOf { it.halves } % (SLOTS_IN_PHRASE * HALVES_IN_SLOT)
    if (second.kind.quality != ChordQuality.MINOR || halvesLeft !in 2 * HALVES_IN_SLOT..3 * HALVES_IN_SLOT) return null
    val (dominant, first) = when (second.pitchClasses.size) {
        3 -> ChordKind.DOMINANT_7 to ChordKind.MAJOR
        4 -> ChordKind.DOMINANT_7 to ChordKind.MAJOR_7
        else -> ChordKind.DOMINANT_13 to ChordKind.MAJOR_9
    }.let { (five, one) -> Chord(second.root + PERFECT_FOURTH, five).simplest to Chord(second.root + MINOR_SEVENTH, one).simplest }
    val key = Tonality(first.root, Scale.IONIAN)
    val home = progression.tonality ?: before.first().asHome.takeIf { before.size > 1 }
    if (home != null && (home.tonic.pitchClass == second.root.pitchClass || home.pitchClasses != key.pitchClasses)) return null
    return ChordPhrase(
        links = listOf(LinkedChord(dominant, move = null), LinkedChord(first, move = null, halves = halvesLeft - HALVES_IN_SLOT)),
        goal = PhraseGoal.TWO_FIVE_ONE,
        // 가락을 이미 얹었으면 으뜸음을 옮기지 않는다. 옮기면 가락도 함께 다른 높이로 간다.
        tonality = key.takeIf { home == null && tune == null },
    )
}

/** 테마의 흐름이 2-5-1 을 지나는 느낌들. */
private val TWO_FIVE_ONE_FEELINGS: Set<ChordFeeling> by lazy {
    ThemeFlow.entries.filter { flow -> flow.progression.chords.windowed(3).any { it.isTwoFiveOne } }.flatMap { it.theme.feelings }.toSet()
}

private val List<Chord>.isTwoFiveOne: Boolean
    get() = map { it.kind.quality } == listOf(ChordQuality.MINOR, ChordQuality.DOMINANT, ChordQuality.MAJOR) &&
        zipWithNext().all { (chord, next) -> (chord.root + PERFECT_FOURTH).pitchClass == next.root.pitchClass }

/** 앞에서부터 [count] 칸에 드는 화음. 끝에 걸친 화음은 칸에 든 만큼만 남긴다. */
internal fun List<LinkedChord>.takeSlots(count: Int): List<LinkedChord> =
    flatMapIndexed { index, link -> List(link.halves) { index } }.take(count * HALVES_IN_SLOT)
        .groupingBy { it }.eachCount()
        .map { (index, halves) -> this[index].copy(halves = halves) }

/** 어느 조로든 옮겨 견줄 수 있게 으뜸음에서부터 잰 [flow]. */
private class FlowShape(val flow: ThemeFlow) {
    val progression: ChordProgression = flow.progression
    val bases: List<List<Int>> = progression.chords.map { it.baseFrom(progression.tonic.pitchClass) }
    val scale: Set<Int> = progression.home.scale.pitchClassesFrom(0)
    val averageSize: Double = progression.chords.averageSize
}

private val FLOW_SHAPES: List<FlowShape> by lazy { ThemeFlow.entries.map(::FlowShape) }

/**
 * 으뜸음을 [tonic] 으로 옮긴 흐름에서, 지금까지의 화음 [bases] 다음에 올 것. [homeTones] 는 첫 화음을 으뜸화음으로 본 조의 음이고,
 * 모두 [tonic] 에서부터 잰다.
 */
private class FlowAhead(
    val shape: FlowShape,
    private val tonic: PitchName,
    private val bases: List<List<Int>>,
    val startsAtHome: Boolean,
    homeTones: List<Int>,
) {

    val theme: SongTheme get() = shape.flow.theme
    val sharedChordCount: Int = bases.count { shape.scale.containsAll(it) }
    val sharedToneCount: Int = homeTones.count { it in shape.scale }

    /** 지나온 화음 수. 한 토막이 안 되면 토막을 막 따라 시작했을 때만 친다. */
    val passed: Int = (shape.bases.size - 1 downTo 1)
        .filter { it >= SLOTS_IN_PHRASE || it == bases.size % SLOTS_IN_PHRASE }
        .firstOrNull { bases.takeLast(it) == shape.bases.take(it) } ?: 0

    val isSecondHalf: Boolean get() = passed >= SLOTS_IN_PHRASE

    /** 앞의 네 화음 가운데 곡의 어느 네 화음에 같은 차례로 나온 것의 수. */
    val heardCount: Int by lazy {
        bases.chunked(SLOTS_IN_PHRASE).maxOf { chords -> chords.zip(shape.bases).count { (one, other) -> one == other } }
    }

    /** 통째로 [song] 뒤에 이은 것. */
    fun wholeAfter(song: ChordProgression): ChordProgression {
        val moved = shape.progression.movedTo(tonic)
        return (if (song.slotCount > SLOTS_IN_PHRASE) moved else moved.take(SLOTS_IN_PHRASE)).after(song.allChords)
    }

    val phrase: ChordPhrase
        get() {
            val end = (passed / SLOTS_IN_PHRASE + 1) * SLOTS_IN_PHRASE
            val goal = if (isSecondHalf) PhraseGoal.SECOND_HALF else PhraseGoal.NEW_FLOW
            return ChordPhrase(shape.progression.movedTo(tonic).links.subList(passed, end), goal, shape.flow)
        }
}

/** [tonic] 에서부터 잰, 색을 뺀 화음. 쌓은 순서로 아래 세 음이다. 7음부터는 블루스처럼 조 밖의 음일 때가 많다. */
private fun Chord.baseFrom(tonic: Int): List<Int> =
    kind.voicing.map { (root.pitchClass + it.semitones - tonic).mod(SEMITONES_PER_OCTAVE) }.distinct().take(3)

private val List<Chord>.averageSize: Double get() = map { it.pitchClasses.size }.average()
