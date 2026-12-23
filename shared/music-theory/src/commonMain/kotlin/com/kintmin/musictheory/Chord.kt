package com.kintmin.musictheory

import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import kotlin.math.abs

private val NATURAL_PITCH_CLASSES = PitchLetter.entries.map { PitchName(it).pitchClass }.toSet()

private val MAJOR_SCALES = List(SEMITONES_PER_OCTAVE) { tonic ->
    Scale.IONIAN.pitchClasses.map { (it + tonic) % SEMITONES_PER_OCTAVE }.toSet()
}

/** 근음의 이름까지 정해진 화음. 어느 높이에서 칠지는 담지 않는다. */
data class Chord(val root: PitchName, val kind: ChordKind) {

    val pitchClasses: Set<Int> = kind.pitchClasses.map { (root.pitchClass + it) % SEMITONES_PER_OCTAVE }.toSet()

    /** 근음부터 쌓은 순서로. 옥타브로 겹친 음은 한 번만 담는다. */
    val notes: List<PitchName> get() = kind.voicing.map { root + it }.distinctBy { it.pitchClass }

    /**
     * 건반이 같은 이름 가운데 임시표가 가장 적은 것. A♯ 장3화음을 B♭ 장3화음이라고 부르는 것과 같다. 근음이 흰 건반이면
     * 임시표가 늘더라도 F♭ 이 아니라 E 라고 부른다.
     */
    val simplest: Chord
        get() = listOf(0, 1, -1)
            .map { copy(root = root + Interval(steps = it, semitones = 0)) }
            .minWith(
                compareBy<Chord> { it.root.pitchClass in NATURAL_PITCH_CLASSES && it.root.accidental != 0 }
                    .thenBy { chord -> kind.voicing.sumOf { abs((chord.root + it).accidental) } },
            )

    /** 이름이 달라도 치는 건반과 근음이 같은가. */
    fun isEnharmonicWith(other: Chord): Boolean = kind == other.kind && root.pitchClass == other.root.pitchClass

    /** 두 화음을 오갈 때 움직이는 거리. 음마다 상대 화음의 가장 가까운 음까지 잰 반음 수를 양쪽 모두 더한다. */
    fun distanceTo(other: Chord): Int =
        pitchClasses.sumOf { it.distanceTo(other.pitchClasses) } + other.pitchClasses.sumOf { it.distanceTo(pitchClasses) }

    /** 두 화음의 음을 모두 담는 장음계가 있는가. 자연단음계는 나란한 장음계와 음이 같아 함께 가려진다. */
    fun sharesScaleWith(other: Chord): Boolean =
        MAJOR_SCALES.any { it.containsAll(pitchClasses) && it.containsAll(other.pitchClasses) }
}

private fun Int.distanceTo(others: Set<Int>): Int =
    others.minOf { minOf((this - it).mod(SEMITONES_PER_OCTAVE), (it - this).mod(SEMITONES_PER_OCTAVE)) }
