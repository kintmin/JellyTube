package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.random.Random

const val BASS_LINE_LENGTH = 4

private const val DO = 0
private const val SOL = 4
private const val TI = 6

/** 장조에서 흔히 이어지는 화음을 베이스로 부른다. 도가 0 이다. 시는 딸림화음의 자리바꿈이고, 나머지는 그 음이 근음이다. */
private val NEXT_BASSES = mapOf(
    0 to listOf(1, 2, 3, 4, 5, 6),
    1 to listOf(3, 4),
    2 to listOf(3, 5),
    3 to listOf(0, 1, 4),
    4 to listOf(0, 3, 5),
    5 to listOf(1, 3, 4, 6),
    6 to listOf(0, 5),
)
private val FIRST_BASSES = listOf(0, 1, 3, 5)

/** 베이스 위에 얹는 세 음의 맨 아래 자리. 도에서 센 반음 수다. 가장 높은 베이스와도 떨어져야 낮은 음이 따로 들린다. */
private val UPPER_BOTTOMS = 5..12

val BASS_LINE_KEYS: Set<Int> = NEXT_BASSES.keys.map(::majorDegree).toSet()

/** 앞 문제 [previous] 와 도의 높이도 움직임도 다른 다음 문제. */
fun nextBassLineQuestion(previous: BassLineQuestion?, random: Random = Random): BassLineQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    return generateSequence { questionOf(doMidi, randomBasses(random)) }.first { it.answer != previous?.answer }
}

private fun randomBasses(random: Random): List<Int> =
    generateSequence(FIRST_BASSES.random(random)) { NEXT_BASSES.getValue(it).random(random) }
        .take(BASS_LINE_LENGTH)
        .toList()

private fun questionOf(doMidi: Int, basses: List<Int>): BassLineQuestion {
    // 아래의 도에서 시로 가면 한 걸음 내려가는 베이스가 크게 뛰어오르는 것으로 들린다.
    val doOctave = if (TI in basses) 0 else -SEMITONES_PER_OCTAVE
    var upper: List<Int>? = null
    val chords = basses.map { bass ->
        val ways = upperVoicesOf(root = if (bass == TI) SOL else bass)
        val next = upper?.let { from -> ways.minBy { way -> way.zip(from).sumOf { (a, b) -> abs(a - b) } } } ?: ways.first()
        upper = next
        val lowest = if (bass == DO) doOctave else majorDegree(bass) - SEMITONES_PER_OCTAVE
        (listOf(lowest) + next).map { doMidi + it }
    }
    return BassLineQuestion(doMidi, chords)
}

/** 화음의 세 음을 가깝게 모아 쌓는 방법들. */
private fun upperVoicesOf(root: Int): List<List<Int>> {
    val classes = listOf(0, 2, 4).map { majorDegree(root + it) % SEMITONES_PER_OCTAVE }
    return UPPER_BOTTOMS
        .filter { it % SEMITONES_PER_OCTAVE in classes }
        .map { bottom -> classes.map { bottom + (it - bottom).mod(SEMITONES_PER_OCTAVE) }.sorted() }
}
