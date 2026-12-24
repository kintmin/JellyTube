package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import kotlin.math.abs
import kotlin.random.Random

/** 절대 음감 문제의 맨 아래 음이 놓이는 세 옥타브. 앞 문제가 어디든 한 옥타브 넘게 떨어진 자리가 모든 음에 남는다. */
private val ABSOLUTE_RANGE = 48 until 48 + 3 * SEMITONES_PER_OCTAVE

/** 상대 음감의 도가 놓이는 자리. 열두 조가 한 번씩 든다. */
private val DO_RANGE = 55 until 55 + SEMITONES_PER_OCTAVE

private val TRIADS = listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.DIMINISHED, ChordKind.AUGMENTED)

/** 앞 문제 [previous] 의 기억으로 풀리지 않는 다음 문제. */
fun nextPitchQuestion(test: PitchTest, previous: PitchQuestion?, random: Random = Random): PitchQuestion =
    if (test.isRelative) relativeQuestion(test, previous, random) else absoluteQuestion(test, previous, random)

private fun absoluteQuestion(test: PitchTest, previous: PitchQuestion?, random: Random): PitchQuestion {
    val previousLowest = previous?.midis?.first()
    // 음을 먼저 뽑아야 자리가 많이 남은 음이 더 자주 나오지 않는다.
    val lowest = ABSOLUTE_RANGE
        .filter { previousLowest == null || abs(it - previousLowest) > SEMITONES_PER_OCTAVE }
        .groupBy { it % SEMITONES_PER_OCTAVE }
        .filterKeys { previousLowest == null || it != previousLowest % SEMITONES_PER_OCTAVE }
        .values.random(random)
        .random(random)
    val voicing = if (test.isChord) TRIADS.random(random).voicing else listOf(Interval.UNISON)
    return PitchQuestion(
        test = test,
        doMidi = lowest - lowest % SEMITONES_PER_OCTAVE,
        midis = voicing.map { lowest + it.semitones },
    )
}

private fun relativeQuestion(test: PitchTest, previous: PitchQuestion?, random: Random): PitchQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    val previousDegree = previous?.let { question ->
        majorDegrees.indexOfFirst { it == question.midis.first() - question.doMidi }
    }
    val degree = majorDegrees.indices.filter { it != previousDegree }.random(random)
    return PitchQuestion(
        test = test,
        doMidi = doMidi,
        midis = List(test.noteCount) { doMidi + majorDegree(degree + it * 2) },
    )
}

private val majorDegrees = Scale.IONIAN.degrees.map { it.semitones }

/** 도에서 장음계를 [index] 칸 올라간 반음 수. 도가 0 이다. */
internal fun majorDegree(index: Int): Int =
    majorDegrees[index % majorDegrees.size] + index / majorDegrees.size * SEMITONES_PER_OCTAVE

/** 이 테스트에 나올 수 있는 건반. */
val PitchTest.keys: Set<Int>
    get() = if (isRelative) Scale.IONIAN.pitchClasses else (0 until SEMITONES_PER_OCTAVE).toSet()
