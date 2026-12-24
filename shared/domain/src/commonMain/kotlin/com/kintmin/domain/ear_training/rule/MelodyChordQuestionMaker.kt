package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.MelodyChordAnswer
import com.kintmin.domain.ear_training.model.MelodyChordAnswer.FIFTH
import com.kintmin.domain.ear_training.model.MelodyChordAnswer.FIRST_CHORD
import com.kintmin.domain.ear_training.model.MelodyChordAnswer.OUTSIDE
import com.kintmin.domain.ear_training.model.MelodyChordAnswer.ROOT
import com.kintmin.domain.ear_training.model.MelodyChordAnswer.SECOND_CHORD
import com.kintmin.domain.ear_training.model.MelodyChordAnswer.THIRD
import com.kintmin.domain.ear_training.model.MelodyChordQuestion
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import kotlin.random.Random

private val TRIADS = listOf(
    ProgressionChord.ONE,
    ProgressionChord.TWO,
    ProgressionChord.THREE,
    ProgressionChord.FOUR,
    ProgressionChord.FIVE,
    ProgressionChord.SIX,
)
private val ROLES = listOf(ROOT, THIRD, FIFTH)

/** 올라가는 반음과 내려가는 반음. */
private val SEMITONE = setOf(1, SEMITONES_PER_OCTAVE - 1)
private const val TRITONE = SEMITONES_PER_OCTAVE / 2

/** 화음 밖의 음이 화음 안으로 움직이는 길. 가까운 쪽이 먼저고, 같으면 내려가는 쪽이 먼저다. */
private val RESOLUTIONS = listOf(-1, 1, -2, 2)

val EarTestLevel.melodyChordAnswers: List<MelodyChordAnswer>
    get() = if (this == EarTestLevel.ADVANCED) ROLES + OUTSIDE else listOf(FIRST_CHORD, SECOND_CHORD)

/** 근음, 3음, 5음 차례의 구성음. 도에서 센 반음 수(0~11)다. */
val ProgressionChord.toneClasses: List<Int> get() = tones.upper

/** 화음 밖의 음 [melody] 가 [chord] 안으로 풀리려면 움직일 반음 수. */
internal fun stepInto(chord: ProgressionChord, melody: Int): Int =
    RESOLUTIONS.first { (melody + it).mod(SEMITONES_PER_OCTAVE) in chord.toneClasses }

/** 이 문제의 멜로디가 [chord] 안으로 풀리는 음. 도에서 센 반음 수(0~11)다. */
fun MelodyChordQuestion.resolutionInto(chord: ProgressionChord): Int =
    (melody + stepInto(chord, melody)).mod(SEMITONES_PER_OCTAVE)

/** 앞 문제 [previous] 와 도의 높이가 다른 다음 문제. */
fun nextMelodyChordQuestion(
    level: EarTestLevel,
    previous: MelodyChordQuestion?,
    random: Random = Random,
): MelodyChordQuestion {
    val doMidi = DO_RANGE.filter { it != previous?.doMidi }.random(random)
    return if (level == EarTestLevel.ADVANCED) roleQuestion(doMidi, random) else pairQuestion(level, doMidi, random)
}

private fun pairQuestion(level: EarTestLevel, doMidi: Int, random: Random): MelodyChordQuestion {
    // 멜로디에 따라 양쪽이 다 답이 될 수 있는 짝만 내야 화음만 듣고 고를 수 없다.
    val (inside, outside) = TRIADS
        .flatMap { one -> TRIADS.map { one to it } }
        .filter { (one, other) -> melodiesOf(level, one, other).isNotEmpty() && melodiesOf(level, other, one).isNotEmpty() }
        .random(random)
    val answer = level.melodyChordAnswers.random(random)
    return MelodyChordQuestion(
        doMidi = doMidi,
        melody = melodiesOf(level, inside, outside).random(random),
        chords = if (answer == FIRST_CHORD) listOf(inside, outside) else listOf(outside, inside),
        answer = answer,
    )
}

/** [inside] 에는 들고 [outside] 에는 들지 않는 음. 초급은 [outside] 와 반음으로 부딪치는 것, 중급은 반음으로도 세온음으로도 부딪치지 않는 것이다. */
private fun melodiesOf(level: EarTestLevel, inside: ProgressionChord, outside: ProgressionChord): List<Int> =
    (inside.toneClasses - outside.toneClasses.toSet()).filter { melody ->
        val distances = outside.toneClasses.map { (melody - it).mod(SEMITONES_PER_OCTAVE) }
        if (level == EarTestLevel.BEGINNER) distances.any { it in SEMITONE } else distances.none { it in SEMITONE + TRITONE }
    }

private fun roleQuestion(doMidi: Int, random: Random): MelodyChordQuestion {
    // 으뜸화음 위에서는 맡은 자리가 계이름과 같아 상대 음감 문제가 된다.
    val chord = (TRIADS - ProgressionChord.ONE).random(random)
    val answer = EarTestLevel.ADVANCED.melodyChordAnswers.random(random)
    val melody = chord.toneClasses.getOrNull(ROLES.indexOf(answer))
        ?: (Scale.IONIAN.pitchClasses - chord.toneClasses.toSet()).random(random)
    return MelodyChordQuestion(doMidi, melody, listOf(chord), answer)
}
