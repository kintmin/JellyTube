package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordSubstitution
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

private const val PERFECT_FOURTH = 5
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

/** 화음을 끼우거나 갈아 끼울 때는 맨 윗소리를 그대로 둔다. 가락까지 달라지면 화음이 바뀐 것이 들리지 않는다. */
internal fun VoicedProgression.substitutedWith(substitution: ChordSubstitution): List<ChordVoices> = when (substitution) {
    ChordSubstitution.SECONDARY_DOMINANT -> withDominantsBetween(aboveNextRoot = PERFECT_FIFTH)
    ChordSubstitution.TRITONE_SUBSTITUTE -> withDominantsBetween(aboveNextRoot = 1)
    ChordSubstitution.REHARMONIZATION -> reharmonized()
    ChordSubstitution.EXTENSION -> chords.map { extended(it) }
    ChordSubstitution.CHROMATIC_SLIDE -> withChromaticSlides()
    ChordSubstitution.PLANING -> planed()
    // 4도는 베이스 바로 위에서 뭉개지기 쉬워 한 옥타브 위부터 쌓는다.
    ChordSubstitution.QUARTAL -> stackedBy(PERFECT_FOURTH, from = SEMITONES_PER_OCTAVE)
    ChordSubstitution.QUINTAL -> stackedBy(PERFECT_FIFTH, from = PERFECT_FIFTH)
    ChordSubstitution.CLUSTER -> chords.map { it.changedTo(VoicedKeys(it.bass, (it.top - 4..it.top).toList())) }
    ChordSubstitution.POLYTONAL -> chords.map { it.changedTo(splitIntoTwoKeys(it), root = it.root) }
    ChordSubstitution.ATONAL -> withoutCenter()
}

/**
 * 베이스에서 [from] 반음 위부터 [interval] 반음씩 네 음을 쌓는다. 멜로디에 닿으면 베이스 바로 위로 내려 쌓고, 그래도 닿는
 * 음은 뺀다. 둘은 남아야 쌓은 간격이 들린다.
 */
private fun VoicedProgression.stackedBy(interval: Int, from: Int): List<ChordVoices> = chords.map { chord ->
    val stacks = listOf(from, interval).map { start -> List(4) { chord.bass + start + it * interval } }
        .filter { isClear(chord.bass, it) }
        .map { stack -> stack.filterIndexed { index, key -> index < 2 || key <= voicer.ceiling } }
    chord.changedTo(VoicedKeys(chord.bass, stacks.maxWith(compareBy({ it.last() <= voicer.ceiling }, { it.size }))))
}

/** 0, 1, 6 과 그것을 뒤집은 0, 5, 6 을 번갈아 쓴다. 앞의 것은 낮은 데서 뭉개지므로 멜로디가 낮으면 뒤의 것만 쓴다. */
private fun VoicedProgression.withoutCenter(): List<ChordVoices> {
    val lowest = (voicer.ceiling - 17).coerceIn(47, 53)
    return chords.mapIndexed { index, chord ->
        val shape = if (index % 2 == 0 && lowest == 53) listOf(0, 1, 6) else listOf(0, 5, 6)
        chord.changedTo(VoicedKeys(chord.bass, shape.map { chord.bass.inOctaveFrom(lowest) + it } - chord.bass))
    }
}

/** 화음마다 두 박 뒤에, 다음 화음의 근음보다 [aboveNextRoot] 반음 위에 세운 속7화음을 끼운다. */
private fun VoicedProgression.withDominantsBetween(aboveNextRoot: Int): List<ChordVoices> =
    chords.flatMapIndexed { index, chord ->
        val next = chords.getOrNull(index + 1) ?: return@flatMapIndexed listOf(chord.lasting(bar))
        val dominant = ChordTones((next.root + aboveNextRoot) % SEMITONES_PER_OCTAVE, ChordKind.DOMINANT_7.pitchClasses)
        val keys = voicer.place(dominant, chord.keys, topGoal = (chord.top + next.top) / 2)
        listOf(chord.lasting(2 * BEAT), next.approachedBy(keys, length = bar - 2 * BEAT, dominant.pitchClasses))
    }

/** 멜로디가 울리는 길이 가운데 화음에 없는 음과, 화음의 음 바로 반음 위에서 부딪치는 음의 몫에 저마다 매기는 비용. */
private const val MISSED_MELODY_COST = 4.0
private const val RUBBING_MELODY_COST = 4.0

/**
 * 조에 맞고 근음이 5도나 한 걸음으로 움직이는 화음 가운데서, [melody] 의 가장 오래 울리는 음을 품고 나머지 음과도 어울리는 것을 고른다.
 * 멜로디가 울리지 않는 화음에서는 맨 윗소리를 가락으로 보고 그대로 둔다. 끝 화음은 제자리로 돌아온다.
 */
internal fun VoicedProgression.reharmonized(melody: Map<ChordSource, Map<Int, Int>> = emptyMap()): List<ChordVoices> = buildList {
    chords.forEachIndexed { index, chord ->
        val previous = lastOrNull()
        val isLast = index > 0 && index == chords.lastIndex
        val heard = melody[chord.source].orEmpty()
        val kept = heard.maxByOrNull { it.value }?.key ?: chord.top
        val replacement = REPLACEMENTS
            .flatMap { intervals ->
                // 맨 윗소리가 근음이면 거기서 끝난 것처럼 들린다. 멜로디는 근음에서 맺기도 한다.
                val places = if (heard.isEmpty()) intervals - 0 else intervals
                places.map { ChordTones(root = (kept - it).mod(SEMITONES_PER_OCTAVE), intervals) }
            }
            .minBy { tones ->
                val outOfScale = tones.pitchClasses.count { it !in scale }
                val sameRootCost = if (tones.root != chord.root) 0 else if (isLast) -1 else 9
                val thinnessCost = if (tones.intervals.size < 5) 1 else 0
                outOfScale * 3 + rootMotionCost(previous?.root, tones.root) + sameRootCost + thinnessCost + tones.melodyCost(heard)
            }
        val keys = if (heard.isEmpty()) {
            voicer.placeUnder(chord.top, replacement, previous?.keys)
        } else {
            voicer.place(replacement, previous?.keys, topGoal = chord.top)
        }
        add(chord.changedTo(keys, tones = replacement.pitchClasses))
    }
}

private fun ChordTones.melodyCost(heard: Map<Int, Int>): Double {
    if (heard.isEmpty()) return 0.0
    val outside = heard.filterKeys { it !in pitchClasses }
    val rubbing = outside.filterKeys { (it - 1).mod(SEMITONES_PER_OCTAVE) in pitchClasses }
    return (MISSED_MELODY_COST * outside.values.sum() + RUBBING_MELODY_COST * rubbing.values.sum()) / heard.values.sum()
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
        isMinor || (chord.root + 11) % SEMITONES_PER_OCTAVE !in scale -> 10
        else -> 11
    }
    val undoubled = VoicedKeys(chord.bass, chord.upper.filter { it == chord.top || !it.isSameNoteAs(chord.top) }.thinTo(6))
    val extensions = listOf(chord.root + seventh, chord.root + 2)
    val added = extensions.filter { note -> undoubled.upper.none { it.isSameNoteAs(note) } }
    return chord.changedTo(
        keys = added.fold(undoubled, VoicedKeys::inserting),
        tones = chord.tones + extensions.map { it % SEMITONES_PER_OCTAVE },
        root = chord.root,
    )
}

/** 다음 화음에 닿기 직전의 세 걸음까지 모든 성부가 반음씩 함께 다가간다. */
private fun VoicedProgression.withChromaticSlides(): List<ChordVoices> = chords.flatMapIndexed { index, chord ->
    val next = chords.getOrNull(index + 1) ?: return@flatMapIndexed listOf(chord.lasting(bar))
    val voiceCount = maxOf(chord.upper.size, next.upper.size).coerceAtMost(6)
    val voices = listOf(chord.bass to next.bass) + chord.upper.spreadTo(voiceCount).zip(next.upper.spreadTo(voiceCount))
    val stepCount = (voices.maxOf { (start, end) -> abs(end - start) } - 1).coerceIn(0, 3)
    val slides = (stepCount downTo 1).map { left ->
        val keys = voices.map { (start, end) -> end - (end - start).coerceIn(-left, left) }
        next.approachedBy(VoicedKeys(keys.first(), keys.drop(1)), length = EIGHTH)
    }
    listOf(chord.lasting(bar - stepCount * EIGHTH)) + slides
}

/** 첫 화음의 모양을 바꾸지 않고 베이스를 따라 옮긴다. */
private fun VoicedProgression.planed(): List<ChordVoices> {
    val shape = chords.first().keys
    return chords.map { chord ->
        val bass = chord.bass.inOctaveFrom(shape.bass - SEMITONES_PER_OCTAVE / 2).raisedTo(LOWEST_KEY)
        chord.changedTo(VoicedKeys(bass, shape.upper.map { it - shape.bass + bass }))
    }
}

/**
 * 아래 손은 제자리에 두고 위 손만 트라이톤만큼 옮긴다. 위 손이 멜로디에 닿으면 그 바로 아래 한 옥타브에 모은다. 아래 손은
 * 3도부터, 뭉개지지 않는 음만 짚는다.
 */
private fun VoicedProgression.splitIntoTwoKeys(chord: ChordVoices): VoicedKeys {
    val left = chord.intervals.filter { it >= 3 }.take(2).map { chord.root.inOctaveFrom(LOWEST_KEY + SEMITONES_PER_OCTAVE) + it }
    val moved = chord.upper.thinTo(4).map { it + SEMITONES_PER_OCTAVE / 2 }
    val gathered = generateSequence(voicer.ceiling - SEMITONES_PER_OCTAVE + 1) { it + 1 }
        .map { lowest -> moved.map { it.inOctaveFrom(lowest) }.sorted() }
    val right = if (moved.last() <= voicer.ceiling) moved else gathered.first { it.first() > chord.bass && isClear(chord.bass, it) }
    return left.filter { it <= voicer.ceiling }.fold(VoicedKeys(chord.bass, right)) { keys, key ->
        VoicedKeys(chord.bass, keys.upper + key).takeIf { isClear(it.bass, it.upper) } ?: keys
    }
}
