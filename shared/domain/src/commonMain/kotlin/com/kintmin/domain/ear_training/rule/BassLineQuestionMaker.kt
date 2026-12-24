package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs
import kotlin.random.Random

const val BASS_LINE_LENGTH = 4

/** 장조에서 흔히 이어지는 화음. 으뜸화음이 0 이다. */
private val NEXT_CHORDS = mapOf(
    0 to listOf(1, 2, 3, 4, 5),
    1 to listOf(3, 4),
    2 to listOf(3, 5),
    3 to listOf(0, 1, 4),
    4 to listOf(0, 3, 5),
    5 to listOf(1, 3, 4),
)
private val FIRST_CHORDS = listOf(0, 1, 3, 5)

/** 베이스 위에 얹는 세 음의 맨 아래 자리. 도에서 센 반음 수다. 가장 높은 베이스와도 떨어져야 낮은 음이 따로 들린다. */
private val UPPER_BOTTOMS = 3..10

/** 베이스 라인에 나올 수 있는 건반. */
val BASS_LINE_KEYS: Set<Int> = NEXT_CHORDS.keys.map(::majorDegree).toSet()

/** 앞 문제 [previous] 와 도의 높이도 움직임도 다른 다음 문제. */
fun nextBassLineQuestion(previous: BassLineQuestion?, random: Random = Random): BassLineQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    return generateSequence { questionOf(doMidi, randomDegrees(random)) }.first { it.answer != previous?.answer }
}

private fun randomDegrees(random: Random): List<Int> =
    generateSequence(FIRST_CHORDS.random(random)) { NEXT_CHORDS.getValue(it).random(random) }
        .take(BASS_LINE_LENGTH)
        .toList()

private fun questionOf(doMidi: Int, degrees: List<Int>): BassLineQuestion {
    var upper: List<Int>? = null
    val chords = degrees.map { degree ->
        val ways = upperVoicesOf(degree)
        val next = upper?.let { from -> ways.minBy { way -> way.zip(from).sumOf { (a, b) -> abs(a - b) } } } ?: ways.first()
        upper = next
        (listOf(majorDegree(degree) - SEMITONES_PER_OCTAVE) + next).map { doMidi + it }
    }
    return BassLineQuestion(doMidi, chords)
}

/** 화음의 세 음을 가깝게 모아 쌓는 방법들. */
private fun upperVoicesOf(degree: Int): List<List<Int>> {
    val classes = listOf(0, 2, 4).map { majorDegree(degree + it) % SEMITONES_PER_OCTAVE }
    return UPPER_BOTTOMS
        .filter { it % SEMITONES_PER_OCTAVE in classes }
        .map { bottom -> classes.map { bottom + (it - bottom).mod(SEMITONES_PER_OCTAVE) }.sorted() }
}
