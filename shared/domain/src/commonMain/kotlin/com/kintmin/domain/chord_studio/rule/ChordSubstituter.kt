package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

private const val PERFECT_FIFTH = 7

/** 리하모니제이션에서 갈아 끼워 볼 화음. 근음에서 잰 거리로 담는다. */
private val REPLACEMENTS: List<Set<Int>> = listOf(
    ChordKind.MAJOR_9.pitchClasses,
    ChordKind.MINOR_9.pitchClasses,
    ChordKind.HALF_DIMINISHED_7.pitchClasses,
    // 벌려 치느라 뺀 5도까지 넣어야 조에 맞는지 가릴 수 있다.
    ChordKind.DOMINANT_7_FLAT_9.pitchClasses + PERFECT_FIFTH,
    ChordKind.DOMINANT_9.pitchClasses,
)

/** 바꾼 화음도 다시 치는 방식의 입력이 되므로 저음은 늘 가온다 아래에 둔다. */
internal fun VoicedProgression.substitutedWith(substitution: ChordSubstitution): List<ChordVoices> = when (substitution) {
    ChordSubstitution.SECONDARY_DOMINANT -> withDominantsBetween(aboveNextBass = PERFECT_FIFTH)
    ChordSubstitution.TRITONE_SUBSTITUTE -> withDominantsBetween(aboveNextBass = 1)
    ChordSubstitution.REHARMONIZATION -> reharmonized()
    ChordSubstitution.EXTENSION -> chords.map { extended(it) }
    ChordSubstitution.CHROMATIC_SLIDE -> withChromaticSlides()
    ChordSubstitution.PLANING -> planed()
    ChordSubstitution.QUARTAL -> chords.map { it.changedTo(it.stackedBy(5)) }
    ChordSubstitution.QUINTAL -> chords.map { it.changedTo(it.stackedBy(PERFECT_FIFTH)) }
    ChordSubstitution.CLUSTER -> chords.map { chord -> chord.changedTo(listOf(chord.lowBass) + (chord.top - 2..chord.top + 2)) }
    ChordSubstitution.POLYTONAL -> chords.map { it.changedTo(it.splitIntoTwoKeys()) }
    ChordSubstitution.ATONAL -> chords.mapIndexed { index, chord ->
        // 0, 1, 6 과 그것을 뒤집은 0, 5, 6 을 번갈아 쓴다.
        val shape = if (index % 2 == 0) listOf(0, 12, 13, 18) else listOf(0, 12, 17, 18)
        chord.changedTo(shape.map { chord.bass + it })
    }
}

private fun ChordVoices.stackedBy(interval: Int): List<Int> = List(5) { bass + it * interval }

/** 화음마다 두 박 뒤에, 다음 화음의 저음보다 [aboveNextBass] 반음 위에 세운 속7화음을 끼운다. */
private fun VoicedProgression.withDominantsBetween(aboveNextBass: Int): List<ChordVoices> =
    chords.flatMapIndexed { index, chord ->
        val next = chords.getOrNull(index + 1) ?: return@flatMapIndexed listOf(chord.changedTo(chord.full))
        val root = next.bass + aboveNextBass
        val upper = (55..79)
            .map { lowest -> listOf(4, 7, 10).map { (root + it).inOctaveFrom(lowest) } }
            .minBy { keys -> keys.sumOf { it.distanceTo(chord.upper) + it.distanceTo(next.upper) } }
        listOf(
            chord.changedTo(chord.full, length = 2 * BEAT),
            next.changedTo(upper + root.inOctaveFrom(43), length = bar - 2 * BEAT),
        )
    }

private fun Int.distanceTo(others: List<Int>): Int = others.minOf { abs(it - this) }

/** 맨 위 음을 품는 화음 가운데 조에 맞고 근음이 5도나 한 걸음으로 움직이는 것을 고른다. 끝 화음은 제자리로 돌아온다. */
private fun VoicedProgression.reharmonized(): List<ChordVoices> {
    var previousRoot: Int? = null
    return chords.mapIndexed { index, chord ->
        val isLast = index > 0 && index == chords.lastIndex
        val (root, intervals) = REPLACEMENTS
            .flatMap { intervals -> (intervals - 0).map { (chord.top - it).mod(SEMITONES_PER_OCTAVE) to intervals } }
            .minBy { (root, intervals) ->
                val outOfScale = intervals.count { (root + it) % SEMITONES_PER_OCTAVE !in scale }
                val sameRootCost = if (!root.isSameNoteAs(chord.bass)) 0 else if (isLast) -1 else 9
                val thinnessCost = if (intervals.size < 5) 1 else 0
                outOfScale * 3 + rootMotionCost(previousRoot, root) + sameRootCost + thinnessCost
            }
        previousRoot = root
        val middle = (intervals - 0 - PERFECT_FIFTH).map { root + it }.filterNot { it.isSameNoteAs(chord.top) }
            .map { it.inOctaveFrom(chord.top - SEMITONES_PER_OCTAVE) }
        chord.changedTo(listOf(root.inOctaveFrom(if (chord.top < 67) LOWEST_KEY else 43)) + middle + chord.top)
    }
}

private fun rootMotionCost(from: Int?, to: Int): Int = when (from?.let { (to - it).mod(SEMITONES_PER_OCTAVE) }) {
    null, 5, 7 -> 0
    1, 2, 10, 11 -> 1
    0 -> 4
    else -> 2
}

/** 7도와 9도를 얹는다. 7도가 없으면 단3화음에는 단7도, 나머지에는 조에 맞는 7도를 쓴다. */
private fun VoicedProgression.extended(chord: ChordVoices): ChordVoices {
    val isMinor = 3 in chord.intervals && 4 !in chord.intervals
    val seventh = when {
        10 in chord.intervals -> 10
        11 in chord.intervals -> 11
        isMinor || (chord.bass + 11) % SEMITONES_PER_OCTAVE !in scale -> 10
        else -> 11
    }
    val upper = chord.upper.filterNot { it.isSameNoteAs(chord.bass) }.thinTo(5)
    val lowest = maxOf(minOf(upper.first(), 72) - 3, chord.bass + 1)
    val added = listOf(seventh, 2).map { (chord.bass + it).inOctaveFrom(lowest) }.filter { key -> upper.none { it.isSameNoteAs(key) } }
    return chord.changedTo(listOf(chord.bass) + upper + added)
}

/** 다음 화음에 닿기 직전의 세 걸음까지 모든 성부가 반음씩 함께 다가간다. */
private fun VoicedProgression.withChromaticSlides(): List<ChordVoices> = chords.flatMapIndexed { index, chord ->
    val next = chords.getOrNull(index + 1) ?: return@flatMapIndexed listOf(chord.changedTo(chord.full))
    val from = chord.full.thinTo(6)
    val to = next.full.thinTo(6)
    val voiceCount = maxOf(from.size, to.size)
    val voices = from.spreadTo(voiceCount).zip(to.spreadTo(voiceCount))
    val stepCount = (voices.maxOf { (start, end) -> abs(end - start) } - 1).coerceIn(0, 3)
    val slides = (stepCount downTo 1).map { left ->
        next.changedTo(voices.map { (start, end) -> end - (end - start).coerceIn(-left, left) }, length = EIGHTH)
    }
    listOf(chord.changedTo(chord.full, length = bar - stepCount * EIGHTH)) + slides
}

/** 첫 화음의 모양을 바꾸지 않고 저음을 따라 옮긴다. */
private fun VoicedProgression.planed(): List<ChordVoices> {
    val shape = chords.first().full
    return chords.map { chord ->
        val bass = chord.bass.inOctaveFrom(shape.first() - SEMITONES_PER_OCTAVE / 2).belowMiddleC()
        chord.changedTo(shape.map { it - shape.first() + bass })
    }
}

/** 아래 손은 제자리에 두고 위 손만 트라이톤만큼 옮긴다. */
private fun ChordVoices.splitIntoTwoKeys(): List<Int> {
    val tritone = SEMITONES_PER_OCTAVE / 2
    val left = listOf(lowBass) + intervals.filter { it > 0 }.take(2).map { lowBass + SEMITONES_PER_OCTAVE + it }
    return left + upper.thinTo(4).map { if (it > 82) it - tritone else it + tritone }
}
