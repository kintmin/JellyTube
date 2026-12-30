package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PitchQuestion
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.musictheory.ChordKind
import com.kintmin.musictheory.Interval
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import kotlin.math.abs
import kotlin.random.Random

/** 절대 음감 문제의 맨 아래 음이 놓이는 세 옥타브. 앞 문제가 어디든 한 옥타브 넘게 떨어진 자리가 모든 음에 남는다. */
private val ABSOLUTE_RANGE = 48 until 48 + 3 * SEMITONES_PER_OCTAVE

private val TRIADS = listOf(ChordKind.MAJOR, ChordKind.MINOR, ChordKind.DIMINISHED, ChordKind.AUGMENTED)

/** 앞 문제 [previous] 의 기억으로 풀리지 않는 다음 문제. */
fun nextPitchQuestion(test: PitchTest, tonality: Tonality, previous: PitchQuestion?, random: Random = Random): PitchQuestion =
    if (test.isRelative) relativeQuestion(test, tonality, previous, random) else absoluteQuestion(test, previous, random)

/** 과가 묻는 다음 문제. 묻는 음을 몇으로 줄였으면 앞 문제와 같은 음도 낸다. 둘이 번갈아 나오면 듣지 않고도 맞힌다. */
fun nextPitchQuestion(asked: LessonQuestions.Pitches, previous: PitchQuestion?, random: Random = Random): PitchQuestion {
    if (asked.keys == asked.tonality.keys) return nextPitchQuestion(asked.test, asked.tonality, previous, random)
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    return PitchQuestion(asked.test, doMidi, midis = listOf(doMidi + asked.keys.random(random)), asked.tonality)
}

/** 앞 문제 [previous] 와 으뜸음의 높이는 같고 음이 다른 다음 문제. */
fun nextPitchQuestionInKeyOf(previous: PitchQuestion, random: Random = Random): PitchQuestion {
    val next = nextPitchQuestion(previous.test, previous.tonality, previous, random)
    return next.copy(doMidi = previous.doMidi, midis = next.midis.map { it - next.doMidi + previous.doMidi })
}

/** 앞 음 [previous] 에서 한 옥타브 넘게 떨어진 음들. 가까우면 앞 음에서 거리를 재어 맞힌다. */
internal fun absoluteMidisAfter(previous: Int?): List<Int> =
    ABSOLUTE_RANGE.filter { previous == null || abs(it - previous) > SEMITONES_PER_OCTAVE }

private fun absoluteQuestion(test: PitchTest, previous: PitchQuestion?, random: Random): PitchQuestion {
    val previousLowest = previous?.midis?.first()
    // 음을 먼저 뽑아야 자리가 많이 남은 음이 더 자주 나오지 않는다.
    val lowest = absoluteMidisAfter(previousLowest)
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

private fun relativeQuestion(test: PitchTest, tonality: Tonality, previous: PitchQuestion?, random: Random): PitchQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    val previousNotes = previous?.let { question -> question.midis.map { it - question.doMidi } }
    val notes = tonality.relativeNotes(test).filter { it != previousNotes }.random(random)
    return PitchQuestion(test = test, doMidi = doMidi, midis = notes.map { doMidi + it }, tonality = tonality)
}

/** 상대 음감 문제로 낼 음들. 도에서 센 반음 수다. */
private fun Tonality.relativeNotes(test: PitchTest): List<List<Int>> {
    if (!test.isChord) return keys.sorted().map { listOf(it) }
    val triads = Scale.IONIAN.degrees.indices.map { degree -> List(test.noteCount) { midiOf(tonicMidi = 0, step = degree + it * 2) } }
    // 단조의 딸림화음은 가운데 솔을 반음 올려야 라로 끌린다.
    return if (this == Tonality.MINOR) triads.map { if (it == MI_SOL_TI) MI_SOL_SHARP_TI else it } else triads
}

private val MI_SOL_TI = listOf(4, 7, 11)
private val MI_SOL_SHARP_TI = listOf(4, 8, 11)

/** 고를 수 있는 건반. */
fun PitchTest.keysIn(tonality: Tonality): Set<Int> = if (isRelative) tonality.keys else (0 until SEMITONES_PER_OCTAVE).toSet()
