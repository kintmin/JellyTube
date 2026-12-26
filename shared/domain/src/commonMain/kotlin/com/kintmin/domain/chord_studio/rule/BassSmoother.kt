package com.kintmin.domain.chord_studio.rule

import com.kintmin.domain.chord_studio.model.ChordProgression
import com.kintmin.musictheory.Chord
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Interval.Companion.UNISON
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

/** 베이스를 모두 근음에 둔 것. */
val ChordProgression.withRootBass: ChordProgression get() = withBass { UNISON }

/** 가운데 화음 몇 개의 베이스를 3도나 5도, 7도로 옮겨 한 걸음씩 이어지게 한 것. */
val ChordProgression.withSmoothBass: ChordProgression
    get() {
        val places = chords.mapIndexed { index, chord ->
            if (index == 0 || index == chords.lastIndex) chord.bassPlaces.filter { it.interval == UNISON } else chord.bassPlaces
        }
        val path = cheapestPath(places.map { it.indices.toList() }) { index, path, at ->
            val place = places[index][at]
            place.ownCost + if (path == null) 0.0 else costBetween(places[index - 1][path.key], place)
        }
        return withBass { index -> places[index][path[index]].interval }
    }

private fun ChordProgression.withBass(intervalOf: (index: Int) -> Interval): ChordProgression =
    copy(links = links.mapIndexed { index, link -> link.copy(chord = link.chord.copy(bassInterval = intervalOf(index))) })

/** 베이스가 화음의 [interval] 을 [key] 에서 짚는 것. */
private class BassPlace(val interval: Interval, val key: Int) {

    /** 근음이 아니면 화음이 흐려진다. 5도를 짚으면 어디에도 앉지 못한 소리가 되어 더 그렇다. */
    val ownCost: Double
        get() = when (interval.steps) {
            THIRD -> 0.5
            FIFTH -> 1.1
            SEVENTH -> 0.8
            else -> 0.0
        }
}

private const val THIRD = 2
private const val FIFTH = 4
private const val SEVENTH = 6

private val Chord.bassPlaces: List<BassPlace>
    get() = kind.bassIntervals.flatMap { interval ->
        BASS_KEYS.filter { (it - root.pitchClass - interval.semitones).mod(SEMITONES_PER_OCTAVE) == 0 }.map { BassPlace(interval, it) }
    }

/** 7도를 짚은 베이스는 한 걸음 내려가야 풀리고, 5도를 짚은 베이스는 지나가는 길에만 어울린다. */
private fun costBetween(from: BassPlace, to: BassPlace): Double {
    val move = to.key - from.key
    val isStep = abs(move) <= 2
    return stepCost(from.key, to.key) +
        (if (from.interval.steps == SEVENTH && move !in -2..-1) 3.0 else 0.0) +
        (if (to.interval.steps == SEVENTH && !isStep) 1.0 else 0.0) +
        (if ((from.interval.steps == FIFTH || to.interval.steps == FIFTH) && !isStep) 1.5 else 0.0)
}
