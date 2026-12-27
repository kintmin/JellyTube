package com.kintmin.domain.ear_training.rule

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

private const val TONIC = 0

/** 으뜸음에서 한 걸음 내려간 음. */
private val BELOW_TONIC = SEMITONES_PER_OCTAVE - 2 until SEMITONES_PER_OCTAVE

/** 베이스 위에 얹는 세 음의 맨 아래 자리. 으뜸음에서 센 반음 수다. 가장 높은 베이스와도 떨어져야 낮은 음이 따로 들린다. */
private val UPPER_BOTTOMS = 5..12

/** 맨 아래 음 [bass] 와 그 위에 모아 얹을 음 [upper]. 으뜸음에서 센 반음 수(0~11)다. */
internal class ChordTones(val bass: Int, val upper: List<Int>)

/**
 * 이어지는 화음마다 울릴 음을 낮은 음부터 담는다. 위의 음은 앞 화음에서 가장 적게 움직인다. [lastTop] 을 주면 마지막 화음의
 * 가장 높은 음이 으뜸음에서 그만큼 떨어진 자리가 된다.
 */
internal fun voicingsOf(
    tonicMidi: Int,
    chords: List<ChordTones>,
    startsHigh: Boolean = false,
    lastTop: Int? = null,
): List<List<Int>> {
    // 아래의 으뜸음에서 그 아래 음으로 가면 한 걸음 내려가는 베이스가 크게 뛰어오르는 것으로 들린다.
    val tonicOctave = if (chords.any { it.bass in BELOW_TONIC }) 0 else -SEMITONES_PER_OCTAVE
    val last = lastTop?.let { top -> upperVoicesOf(chords.last().upper).first { it.last() % SEMITONES_PER_OCTAVE == top } }
    var upper: List<Int>? = null
    return chords.mapIndexed { index, chord ->
        val ways = if (last != null && index == chords.lastIndex) listOf(last) else upperVoicesOf(chord.upper)
        // 마지막 자리가 정해져 있으면 그 앞 화음이 양쪽에 가까운 자리를 골라야 한꺼번에 뛰지 않는다.
        val following = last?.takeIf { index == chords.lastIndex - 1 }
        val next = upper?.let { from -> ways.minBy { way -> way.distanceTo(from) + (following?.distanceTo(way) ?: 0) } }
            ?: if (startsHigh) ways.last() else ways.first()
        upper = next
        val lowest = if (chord.bass == TONIC) tonicOctave else chord.bass - SEMITONES_PER_OCTAVE
        (listOf(lowest) + next).map { tonicMidi + it }
    }
}

private fun List<Int>.distanceTo(other: List<Int>): Int = zip(other).sumOf { (a, b) -> abs(a - b) }

/** 음 [classes] 를 가깝게 모아 쌓는 방법들. */
private fun upperVoicesOf(classes: List<Int>): List<List<Int>> = UPPER_BOTTOMS
    .filter { it % SEMITONES_PER_OCTAVE in classes }
    .map { bottom -> classes.map { bottom + (it - bottom).mod(SEMITONES_PER_OCTAVE) }.sorted() }

/**
 * 채점한 뒤 따로 들려줄 베이스의 높이. [fromTonic] 은 으뜸음에서 센 반음 수(0~11)다. 으뜸음과 그 아래 음은 문제의 [basses] 에
 * 서로가 있으면 그 옆에, 없으면 가까운 옥타브로 낸다. 다른 음까지 함께 견주면 이웃한 두 음이 한 옥타브 가까이 벌어진다.
 */
internal fun bassMidiNear(basses: List<Int>, tonicMidi: Int, fromTonic: Int): Int {
    val midi = tonicMidi - SEMITONES_PER_OCTAVE + fromTonic
    val (ways, neighbors) = when (fromTonic) {
        TONIC -> listOf(midi, midi + SEMITONES_PER_OCTAVE) to BELOW_TONIC
        in BELOW_TONIC -> listOf(midi, midi - SEMITONES_PER_OCTAVE) to TONIC..TONIC
        else -> return midi
    }
    val anchors = basses.filter { (it - tonicMidi).mod(SEMITONES_PER_OCTAVE) in neighbors }.ifEmpty { basses }
    return ways.minBy { way -> anchors.minOf { abs(it - way) } }
}
