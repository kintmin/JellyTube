package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordPattern
import com.kintmin.domain.chord_studio.model.ChordPerformance
import com.kintmin.domain.chord_studio.model.ChordPlacement
import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.domain.chord_studio.model.ChordSample
import com.kintmin.domain.chord_studio.model.ChordVariation
import com.kintmin.domain.chord_studio.model.HeardMelody
import com.kintmin.domain.chord_studio.model.LinkedChord
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.PitchName

/** 옛 노래 831곡에서 사람이 붙인 화음의 91% 가 멜로디를 이만큼 담는다. */
private const val SUITING_SHARE = 0.5

internal val TRIAD_KINDS = listOf(ChordKind.MAJOR, ChordKind.MINOR)
internal val TRIADS = PitchName.COMMON.flatMap { root -> TRIAD_KINDS.map { Chord(root, it).simplest } }

/**
 * [links] 를 [pattern] 으로 칠 때 [index] 번째와 함께 들릴 멜로디. 아직 없는 번째면 그 뒤에 이을 화음으로 본다. 곡에 음이 없으면
 * null 이다.
 */
fun ChordPlacement.melodyUnder(links: List<LinkedChord>, index: Int, pattern: ChordPattern): HeardMelody? {
    val whole = score.toneTicksIn(listOf(0 until Int.MAX_VALUE)).ifEmpty { return null }
    val flow = ChordProgression(if (index in links.indices) links else links + LinkedChord(TRIADS.first(), move = null))
    val phrase = voicedProgressionOf(ChordSample.Linked(flow), placement = this, pattern = pattern)
        .playedBy(ChordVariation(pattern = pattern)).phrase
    // 화음을 되풀이하거나 거꾸로 치는 방식도 있다.
    val ranges = phrase.cues.zip(phrase.cues.drop(1).map { it.startTick } + phrase.endTick)
        .filter { (cue, _) -> cue.chordIndex == index }
        .map { (cue, endTick) -> startTick + cue.startTick until startTick + endTick }
    return HeardMelody(under = score.toneTicksIn(ranges), whole = whole)
}

/**
 * [pattern] 으로 화음을 이어 칠 때 화음마다 함께 들릴 멜로디. 멜로디가 끝나거나 곡에 붙여 둔 다음 화음이 나올 때까지다. 곡에 음이
 * 있어야 하고, [pattern] 은 화음마다 같은 길이를 치는 것이어야 한다.
 */
internal fun ChordPlacement.melodiesUnder(pattern: ChordPattern): List<HeardMelody> {
    val (first, second) = tryOut(pattern).cues.map { it.startTick }
    val chordTicks = second - first
    val melodyEndTick = score.pitchedLayers.values.flatMap { it.notes }.maxOf { it.endTick }
    val nextSectionTick = score.chordSections.map { it.startTick }.filter { it > startTick }.minOrNull() ?: Int.MAX_VALUE
    val whole = score.toneTicksIn(listOf(0 until Int.MAX_VALUE))
    return generateSequence(startTick) { it + chordTicks }
        .takeWhile { it < melodyEndTick && it + chordTicks <= nextSectionTick }
        .toList().ifEmpty { listOf(startTick) }
        .map { HeardMelody(under = score.toneTicksIn(listOf(it until it + chordTicks)), whole = whole) }
}

/** 화음마다 얼마나 치는지 보려고 같은 화음 둘을 곡의 박자로 쳐 본 것. */
internal fun ChordPlacement.tryOut(pattern: ChordPattern): ChordPerformance {
    val twoChords = ChordProgression(List(2) { LinkedChord(TRIADS.first(), move = null) })
    return performChords(ChordSample.Linked(twoChords), pattern, MelodyInstrument.LEAD, placement = this)
}

/** 붙일 자리부터 뒤에 울리는 멜로디. 다시 연 화음이면 그 화음이 끝날 때까지만 본다. */
private val ChordPlacement.melodyNotes: List<MelodyNote>
    get() {
        val endTick = section?.endTick ?: Int.MAX_VALUE
        return score.pitchedLayers.filterKeys { it != layerIndex }.values
            .filter { it.instrument != MelodyInstrument.BASS }
            .flatMap { it.notes }
            .filter { it.endTick > startTick && it.startTick < endTick }
    }

/** 붙일 자리부터 뒤에 울리는 멜로디를 그 자리부터 잰 것. */
internal val ChordPlacement.melodyFromStart: List<MelodyNote>
    get() = melodyNotes.map { it.copy(startTick = it.startTick - startTick) }

/** 멜로디가 머무는 가장 낮은 건반. 잠깐 내려가는 음은 길이로 잰 20% 까지 건너뛴다. 멜로디가 없으면 null 이다. */
internal val ChordPlacement.melodyBottom: Int?
    get() {
        val notes = melodyNotes.sortedBy { it.midi }
        val ticksUpTo = notes.runningFold(0) { ticks, note -> ticks + note.lengthTick }.drop(1)
        return notes.zip(ticksUpTo).firstOrNull { (_, ticks) -> ticks * 5 >= ticksUpTo.last() }?.first?.midi?.coerceAtLeast(MIDDLE_C)
    }

/** 붙일 자리부터 뒤에 이미 멜로디가 있어 가락을 새로 얹을 수 없는가. 다시 연 화음에 얹혀 있던 가락은 계속 고친다. */
val ChordPlacement.hasMelody: Boolean get() = section?.song?.tune == null && melodyBottom != null

/** 붙일 자리부터 뒤에 다른 화음도 멜로디도 없어, 붙이는 것이 길어져도 겹쳐 울리지 않는가. */
val ChordPlacement.hasRoom: Boolean
    get() = score.pitchedLayers.values.none { layer -> layer.notes.any { it.endTick > startTick } }

/** 붙일 자리부터 뒤에 이미 다른 소리가 있어, 화음을 밀면 어긋나는가. 드럼과 음원까지 본다. */
val ChordPlacement.hasSoundAhead: Boolean get() = score.endMs > score.msOf(startTick)

/** 이어 붙일 가락이 앞 마디까지 부른 마지막 음. */
internal val ChordPlacement.lastTuneKey: Int?
    get() = tuneLayer?.notes?.filter { it.endTick <= startTick }?.maxByOrNull { it.endTick }?.midi

/**
 * 멜로디가 울리는 길이의 절반 이상이 화음의 음이고, 화음이 곡의 조를 벗어나는 음은 멜로디가 부르는 것뿐인가. 함께 들리는 멜로디가
 * 없으면 어울린다고도 하지 않는다.
 */
fun Chord.suits(melody: HeardMelody): Boolean = coversMost(melody) && melody.scales.values.any { staysIn(it, melody) }

/** 화음이 [scale] 을 벗어나는 음은 함께 들리는 멜로디가 부르는 것뿐인가. */
internal fun Chord.staysIn(scale: Set<Int>, melody: HeardMelody): Boolean = pitchClasses.all { it in scale || it in melody.under }

private fun Chord.coversMost(melody: HeardMelody): Boolean = shareOf(melody.under) >= SUITING_SHARE

/** 어울리는 것이 먼저고, 곡의 조를 벗어나기만 하는 것이 다음이다. 어느 조에도 들지 않는 종류가 있어 둘로만 가를 수 없다. */
internal val HeardMelody.suitingFirst: Comparator<Chord>
    get() = compareBy({ !it.suits(this) }, { !it.coversMost(this) })

/** 이 종류를 [melody] 에 가장 어울리는 음에서 시작한 것. */
fun ChordKind.bestFor(melody: HeardMelody): Chord = PitchName.COMMON.map { Chord(it, this).simplest }.minWith(melody.bestFit)

/** [melody] 에 어울리는 3화음. 나은 것부터 준다. */
fun recommendTriads(melody: HeardMelody): List<Chord> = TRIADS.filter { it.suits(melody) }.sortedWith(melody.bestFit)

/** 여러 화음을 이은 것은 한 마디가 아니라 곡 전체의 조에 맞춰 옮긴다. */
fun ChordProgression.movedInto(melody: HeardMelody): ChordProgression {
    val scales = melody.scales.values
    return PitchName.COMMON.map(::startingOn).minWith(
        compareBy<ChordProgression> { moved -> scales.minOf { scale -> moved.chords.sumOf { it.countOutside(scale) } } }
            .thenByDescending { moved -> moved.chords.sumOf { it.shareOf(melody.whole) } },
    )
}

/** 함께 들리는 음을 많이 담은 것, 곡의 조를 덜 벗어나는 것, 곡에 흔한 음으로 된 것 순서로 낫다. */
private val HeardMelody.bestFit: Comparator<Chord>
    get() {
        val scales = scales.values
        return compareByDescending<Chord> { it.shareOf(under) }
            .thenBy { chord -> scales.minOf { chord.countOutside(it) } }
            .thenByDescending { it.shareOf(whole) }
    }

private fun Chord.countOutside(scale: Set<Int>): Int = pitchClasses.count { it !in scale }

internal fun Chord.shareOf(ticks: Map<Int, Int>): Double =
    if (ticks.isEmpty()) 0.0 else ticks.filterKeys { it in pitchClasses }.values.sum() / ticks.values.sum().toDouble()

internal fun MelodyScore.toneTicksIn(ranges: List<IntRange>): Map<Int, Int> =
    pitchedLayers.values.flatMap { it.notes }.toneTicksIn(ranges)

/** 음의 종류마다 [ranges] 동안 울리는 길이. */
internal fun List<MelodyNote>.toneTicksIn(ranges: List<IntRange>): Map<Int, Int> = this
    .flatMap { note -> ranges.map { note to minOf(note.endTick, it.last + 1) - maxOf(note.startTick, it.first) } }
    .filter { (_, ticks) -> ticks > 0 }
    .groupingBy { (note, _) -> note.midi % SEMITONES_PER_OCTAVE }
    .fold(0) { sum, (_, ticks) -> sum + ticks }

/** 소리가 나고 음높이가 있는 레이어. 드럼은 줄마다 다른 악기라 음높이가 없다. */
internal val MelodyScore.pitchedLayers: Map<Int, MelodyNoteLayer>
    get() = layers.withIndex()
        .filter { (_, layer) -> layer is MelodyNoteLayer && !layer.instrument.isDrums && !layer.isMuted && layer.volume > 0f }
        .associate { (index, layer) -> index to layer as MelodyNoteLayer }
