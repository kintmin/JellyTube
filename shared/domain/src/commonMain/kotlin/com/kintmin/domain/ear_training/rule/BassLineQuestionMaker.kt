package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.random.Random

const val BASS_LINE_LENGTH = 4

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

private fun questionOf(doMidi: Int, basses: List<Int>) = BassLineQuestion(
    doMidi = doMidi,
    chords = voicingsOf(
        doMidi = doMidi,
        chords = basses.map { bass ->
            val root = if (bass == TI) SOL else bass
            ChordTones(bass = majorDegree(bass), upper = listOf(0, 2, 4).map { majorDegree(root + it) % SEMITONES_PER_OCTAVE })
        },
    ),
)
