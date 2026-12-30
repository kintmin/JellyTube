package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.NextChords
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordMove
import com.kintmin.musictheory.ChordQuality
import com.kintmin.musictheory.Interval.Companion.MINOR_SECOND
import com.kintmin.musictheory.Interval.Companion.PERFECT_FIFTH
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Tonality

/** 음계의 음을 하나 걸러 셋이나 넷 쌓으면 되는 것. */
private val DIATONIC_KINDS = listOf(
    ChordKind.MAJOR, ChordKind.MINOR, ChordKind.DIMINISHED,
    ChordKind.MAJOR_7, ChordKind.MINOR_7, ChordKind.DOMINANT_7, ChordKind.HALF_DIMINISHED_7,
)

/**
 * [progression] 의 [index] 번째 자리에 지금 화음 대신 올 수 있는 것. 지금 화음의 얹은 음만 바꾼 것과 앞 화음 뒤에 올 수 있는
 * 화음에, 앞 화음이 없으면 종류마다 하나씩 으뜸음에 놓은 것에, 그 조의 화음을 더한다. [melody] 에 어울리는 것, 다음 화음까지 이어지는
 * 것, 조를 벗어나지 않는 것 순서로 앞에 둔다. 다음 화음으로 끌고 가는 것은 [approachesAt] 에 있어 여기서는 뺀다.
 */
fun recommendReplacements(progression: ChordProgression, index: Int, melody: HeardMelody? = null): List<LinkedChord> {
    val before = progression.take(index)
    val previous = before.allChords.lastOrNull()
    val current = progression.chords[index]
    val next = progression.chords.getOrNull(index + 1)
    val home = progression.home
    val scale = home.pitchClasses
    val following = if (previous == null) {
        ChordKind.entries.map { LinkedChord(melody?.let(it::bestFor) ?: Chord(home.tonic, it).simplest, move = null) }
    } else {
        recommendNextChords(before, melody)
    }
    val inKey = PitchName.COMMON.flatMap { root -> DIATONIC_KINDS.map { Chord(root, it).simplest } }.filter { it.isDiatonicIn(home) }
    val added = (melody?.let(::recommendTriads).orEmpty() + inKey).filter { previous == null || it.isMoveFrom(previous) }
    val recolored = current.recolored.filter { previous == null || !previous.pitchClasses.containsAll(it.pitchClasses) }
    fun List<Chord>.linked() = map { LinkedChord(it, move = it.moveAfter(before.allChords)) }
    val shownElsewhere = progression.approachesAt(index).values.map { it.chord } + current
    val replacements = (recolored.linked() + following + added.linked())
        .distinctBy { it.chord.root.pitchClass to it.chord.kind }
        .filter { link -> shownElsewhere.none { it.isEnharmonicWith(link.chord) } }
    val leading = replacements.filter { next == null || it.chord.leadsTo(next) }.toSet()
    return replacements.sortedWith(
        compareBy<LinkedChord, Chord>(melody?.suitingFirst ?: compareBy { 0 }) { it.chord }
            .thenBy { it !in leading }
            .thenBy { !scale.containsAll(it.chord.pitchClasses) },
    )
}

/** 속7화음으로 불러 풀릴 수 있는 화음. */
private val RESOLVED_QUALITIES = setOf(ChordQuality.MAJOR, ChordQuality.MINOR, ChordQuality.DOMINANT)

/**
 * [index] 번째 자리에 놓으면 다음 화음으로 끌고 가는 속7화음을 방법마다 하나씩. 화음을 통째로 바꾸는 변주와 달리 여기 한 곳에만 놓는다.
 */
fun ChordProgression.approachesAt(index: Int): Map<ChordSubstitution, LinkedChord> {
    val next = chords.getOrNull(index + 1)?.takeIf { it.kind.quality in RESOLVED_QUALITIES } ?: return emptyMap()
    val before = take(index).allChords
    return mapOf(ChordSubstitution.SECONDARY_DOMINANT to PERFECT_FIFTH, ChordSubstitution.TRITONE_SUBSTITUTE to MINOR_SECOND)
        .mapValues { (_, interval) -> Chord(next.root + interval, ChordKind.DOMINANT_7).simplest }
        .filterValues { chord -> !chord.isEnharmonicWith(chords[index]) && (before.isEmpty() || chord.isMoveFrom(before.last())) }
        .mapValues { (_, chord) -> LinkedChord(chord, move = chord.moveAfter(before)) }
}

/**
 * 고른 것이 없으면 앞 화음에서 오는 길이나 다음 화음으로 가는 길에 이름이 있는 것, 그 조의 화음, 지금 화음의 얹은 음만 바꾼 것,
 * [melody] 에 어울리는 3화음을 앞에 둔다.
 */
fun List<LinkedChord>.arrangedAt(
    progression: ChordProgression,
    index: Int,
    feeling: ChordFeeling?,
    melody: HeardMelody? = null,
): NextChords {
    val next = progression.chords.getOrNull(index + 1)
    val home = progression.home
    val recolored = progression.chords[index].recolored
    return arranged(feeling) { link ->
        link.isFamiliarWith(melody) || link.chord.isDiatonicIn(home) || (next != null && link.chord.hasNamedMoveTo(next)) ||
            recolored.any { it.isEnharmonicWith(link.chord) }
    }
}

private fun Chord.isDiatonicIn(tonality: Tonality): Boolean = kind in DIATONIC_KINDS && tonality.pitchClasses.containsAll(pitchClasses)

/** 넘어가는 길에 이름이 있거나 두 화음이 한 조에 드는가. */
internal fun Chord.leadsTo(next: Chord): Boolean = next.isMoveFrom(this) && (sharesScaleWith(next) || hasNamedMoveTo(next))

/** 길이 닿는 화음에 음을 더 얹은 것도 같은 구실을 한다. */
private fun Chord.hasNamedMoveTo(next: Chord): Boolean = ChordMove.entries.any { move ->
    move.nextOf(listOf(this)).firstOrNull()?.let {
        it.root.pitchClass == next.root.pitchClass && (it.kind == next.kind || (it.kind.quality ?: return@let false) == next.kind.quality)
    } ?: false
}

/** 근음과 장단은 두고 얹은 음만 바꾼 것. 3도로 쌓지 않은 화음은 쌓은 방식을 둔다. 지금 화음도 제자리에 담는다. */
internal val Chord.recolored: List<Chord>
    get() = ChordKind.entries
        .filter { if (kind.quality == null) it.stack == kind.stack else it.quality == kind.quality }
        .map { changedTo(it).simplest }

/** 권한 순서대로 보아 앞뒤 화음과 근음이 모두 다른 첫째. 그래야 화음이 하나 는 것으로 들린다. */
fun List<LinkedChord>.firstBetween(previous: Chord, next: Chord?): LinkedChord? = firstOrNull { link ->
    listOfNotNull(previous, next).none { it.root.pitchClass == link.chord.root.pitchClass }
}
