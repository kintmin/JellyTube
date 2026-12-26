package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordFeeling
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordStyle
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.chord_studio.model.NextChords
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.ChordMove
import com.kintmin.musictheory.ChordQuality
import com.kintmin.musictheory.PitchName
import com.kintmin.musictheory.Tonality

/**
 * [progression] 뒤에 올 수 있는 화음. 이름 붙은 길로 닿는 화음에, 나머지 종류를 앞 화음에서 가장 부드럽게 이어지는 자리에 하나씩
 * 놓아 더하고, 함께 들릴 [melody] 가 있으면 거기 어울리는 3화음도 모두 더한다. 멜로디에 어울리는 것, 처음 화음으로 돌아가는 것,
 * 처음 화음과 쌓은 방식이 같은 것, 어울리는 3화음, 길이 느낌을 만드는 것 순서로 앞에 두고, 제 소리가 느낌을 만드는 것은 부드럽게
 * 이어지는 순서다. 같은 화음은 한 번만 권한다.
 */
fun recommendNextChords(progression: ChordProgression, melody: HeardMelody? = null): List<LinkedChord> {
    val chords = progression.allChords
    val first = chords.first()
    val last = chords.last()
    val byMelody = melody?.suitingFirst ?: compareBy { 0 }
    val named = namedNextsOf(chords)
    val triads = melody?.let(::recommendTriads).orEmpty().filter { it.isMoveFrom(last) }
    val placed = ChordKind.entries.mapNotNull { it.placedAfter(last, named, byMelody) }
    val nexts = (named + (triads + placed).map { LinkedChord(it, move = null) })
        .distinctBy { it.chord.root.pitchClass to it.chord.kind }
    val (feltByMove, feltBySound) = nexts.partition { it.impressionOfMove != null }
    val steps = feltBySound.map { it to Step(from = last, to = it.chord) }
    return (feltByMove.sortedBy { it.impression.feelings.first() } + steps.sortedBy { it.second }.map { it.first })
        .sortedWith(
            compareBy<LinkedChord, Chord>(byMelody) { it.chord }
                .thenBy { !it.chord.isEnharmonicWith(first) }
                .thenBy { it.chord.kind.stack != first.kind.stack }
                .thenBy { next -> triads.indexOfFirst { it.isEnharmonicWith(next.chord) }.takeIf { it >= 0 } ?: triads.size },
        )
}

/** null 은 가리지 않는다는 뜻이다. */
fun LinkedChord.matches(feeling: ChordFeeling?, style: ChordStyle?): Boolean =
    (feeling == null || feeling in impression.feelings) && (style == null || style in styles)

/** 고른 것이 없으면 이름 붙은 길과 [melody] 에 어울리는 3화음을 모두 앞에 둔다. */
fun List<LinkedChord>.arrangedFor(feeling: ChordFeeling?, style: ChordStyle?, melody: HeardMelody? = null): NextChords =
    arranged(feeling, style) { it.isFamiliarWith(melody) }

internal fun LinkedChord.isFamiliarWith(melody: HeardMelody?): Boolean =
    move != null || (melody != null && chord.kind in TRIAD_KINDS && chord.suits(melody))

internal inline fun List<LinkedChord>.arranged(
    feeling: ChordFeeling?,
    style: ChordStyle?,
    isFamiliar: (LinkedChord) -> Boolean,
): NextChords {
    val (matching, others) = partition { if (feeling == null && style == null) isFamiliar(it) else it.matches(feeling, style) }
    return NextChords(matching, others.filter(isFamiliar))
}

/**
 * 느낌을 고르지 않았을 때 따를 첫 화음의 느낌. 맨 3화음은 어느 느낌으로든 넘어가는 출발점이고 딸림, 감, 증화음과 계류화음은
 * 풀리는 길이 먼저라, 한 느낌으로 좁히지 않고 null 이다.
 */
val ChordProgression.leadingFeeling: ChordFeeling?
    get() {
        val first = allChords.first().kind
        val isOpen = first in OPEN_KINDS || first.quality in RESOLVING_QUALITIES
        return first.impression.feelings.first().takeUnless { isOpen }
    }

private val OPEN_KINDS =
    setOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.SUS_4, ChordKind.DOMINANT_7_SUS_4, ChordKind.DOMINANT_9_SUS_4)
private val RESOLVING_QUALITIES = setOf(ChordQuality.DOMINANT, ChordQuality.DIMINISHED, ChordQuality.AUGMENTED)

private fun namedNextsOf(chords: List<Chord>): List<LinkedChord> = buildList {
    ChordMove.entries.forEach { move ->
        val next = move.nextOf(chords).firstOrNull { next -> none { it.chord.isEnharmonicWith(next) } }
        if (next != null) add(LinkedChord(next, move))
    }
}

private fun ChordKind.placedAfter(previous: Chord, named: List<LinkedChord>, byMelody: Comparator<Chord>): Chord? {
    // 조성 안의 화음끼리 음만 적게 움직이면 C 다음에 Cm7 과 음이 같은 E♭6 가 골라진다. 이름 붙은 길이 닿는 근음이라야 할 일이 있다.
    val namedRoots = named.map { it.chord }
        .filter { previous.kind.quality != null && quality != null && it.kind.quality == quality }
        .map { it.root }
    return namedRoots.ifEmpty { PitchName.COMMON.map { previous.root + it.aboveC } }
        .map { Chord(it, this) }
        .filter { it.isMoveFrom(previous) }
        .minWithOrNull(byMelody.thenBy { Step(from = previous, to = it) })
        ?.simplest
}

/** 새로 울리는 음이 없거나 같은 근음 위에 음만 더한 것은 다음 화음으로 넘어간 것으로 들리지 않는다. */
internal fun Chord.isMoveFrom(previous: Chord): Boolean {
    val hasNewNote = !previous.pitchClasses.containsAll(pitchClasses)
    val isStacked = root.pitchClass == previous.root.pitchClass && pitchClasses.containsAll(previous.pitchClasses)
    return hasNewNote && !isStacked
}

/** 두 화음 사이의 걸음. 같은 조 안에서 걷는 것이 먼저고, 그 안에서 음을 적게 움직이는 것이 먼저다. */
private class Step(from: Chord, to: Chord) : Comparable<Step> {
    private val leavesScale = !from.sharesScaleWith(to)
    private val distance = from.distanceTo(to)

    override fun compareTo(other: Step): Int = compareValuesBy(this, other, { it.leavesScale }, { it.distance })
}

/** [chords] 를 [preceding] 뒤에 차례로 잇는다. 넘어가는 길에 이름이 있으면 함께 담는다. */
fun progressionOf(
    chords: List<Chord>,
    preceding: List<Chord> = emptyList(),
    tonality: Tonality? = null,
): ChordProgression = ChordProgression(chords.map { LinkedChord(it, move = null) }, preceding, tonality).withMoves()

/** 화음은 그대로 두고 [preceding] 에 이어지게 한 것. */
fun ChordProgression.after(preceding: List<Chord>): ChordProgression =
    if (preceding == this.preceding) this else copy(preceding = preceding).withMoves()

/** 넘어가는 길의 이름을 앞 화음에 맞춰 다시 찾은 것. */
internal fun ChordProgression.withMoves(): ChordProgression =
    copy(links = links.mapIndexed { index, link -> link.copy(move = link.chord.moveAfter(preceding + chords.take(index))) })

/** [before] 뒤에서 이 화음으로 넘어오는 길. */
internal fun Chord.moveAfter(before: List<Chord>): ChordMove? = ChordMove.entries.takeIf { before.isNotEmpty() }?.firstOrNull { move ->
    move.nextOf(before).any { it.isEnharmonicWith(this) }
}
