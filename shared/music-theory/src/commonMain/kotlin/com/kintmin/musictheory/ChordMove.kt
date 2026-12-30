package com.kintmin.musictheory

import com.kintmin.musictheory.Interval.Companion.AUGMENTED_FOURTH
import com.kintmin.musictheory.Interval.Companion.AUGMENTED_UNISON
import com.kintmin.musictheory.Interval.Companion.MAJOR_SECOND
import com.kintmin.musictheory.Interval.Companion.MAJOR_SEVENTH
import com.kintmin.musictheory.Interval.Companion.MAJOR_SIXTH
import com.kintmin.musictheory.Interval.Companion.MAJOR_THIRD
import com.kintmin.musictheory.Interval.Companion.MINOR_SECOND
import com.kintmin.musictheory.Interval.Companion.MINOR_SEVENTH
import com.kintmin.musictheory.Interval.Companion.MINOR_SIXTH
import com.kintmin.musictheory.Interval.Companion.MINOR_THIRD
import com.kintmin.musictheory.Interval.Companion.PERFECT_FIFTH
import com.kintmin.musictheory.Interval.Companion.PERFECT_FOURTH
import com.kintmin.musictheory.Interval.Companion.UNISON
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE

/**
 * 앞의 화음들에서 다음 화음으로 가는 길. 같은 화음에 닿는 길이 여럿이면 먼저 적은 것이 그 사이를 더 잘
 * 설명한다.
 */
enum class ChordMove(private val rule: (List<Chord>) -> List<Chord>) {
    // 풀려서 닿는 길. RETURN 보다 앞에 있어야 처음 화음으로 풀릴 때도 이 이름이 남는다.
    MINOR_PLAGAL_RETURN({ chords ->
        chords.take(1).filter { it.kind.quality == ChordQuality.MAJOR && chords.last().isMinorFourthOf(it) }
    }),
    AUTHENTIC_CADENCE(PERFECT_FOURTH, ChordKind.MAJOR, ChordQuality.DOMINANT),
    MINOR_AUTHENTIC_CADENCE(PERFECT_FOURTH, ChordKind.MINOR, ChordQuality.DOMINANT),
    TRITONE_SUBSTITUTION(MAJOR_SEVENTH, ChordKind.MAJOR, ChordQuality.DOMINANT),
    BACKDOOR_CADENCE(MAJOR_SECOND, ChordKind.MAJOR_7, ChordQuality.DOMINANT),
    LEADING_TONE_TO_MAJOR(MINOR_SECOND, ChordKind.MAJOR, ChordQuality.DIMINISHED),
    LEADING_TONE_TO_MINOR(MINOR_SECOND, ChordKind.MINOR, ChordQuality.DIMINISHED),
    PASSING_DIMINISHED_RESOLUTION(MAJOR_SEVENTH, ChordKind.MINOR_7, ChordKind.DIMINISHED_7),
    AUGMENTED_RESOLUTION(PERFECT_FOURTH, ChordKind.MAJOR, ChordQuality.AUGMENTED),
    AUGMENTED_SIXTH_RESOLUTION(MAJOR_SEVENTH, ChordKind.MAJOR, ChordKind.WHOLE_TONE),
    TRISTAN_PROGRESSION(MAJOR_SEVENTH, ChordKind.DOMINANT_7, ChordKind.TRISTAN),
    SUSPENSION_RESOLUTION(UNISON, ChordKind.MAJOR, ChordKind.SUS_4),
    DOMINANT_SUSPENSION_RESOLUTION(UNISON, ChordKind.DOMINANT_7, ChordKind.DOMINANT_7_SUS_4),
    SUSPENDED_CADENCE(PERFECT_FOURTH, ChordKind.MAJOR, ChordKind.SUS_4, ChordKind.DOMINANT_7_SUS_4),
    SUSPENDED_NINTH_CADENCE(PERFECT_FOURTH, ChordKind.MAJOR_9, ChordKind.DOMINANT_9_SUS_4),
    RETURN({ chords -> chords.take(1).filterNot { it.isEnharmonicWith(chords.last()) } }),

    DOMINANT(PERFECT_FIFTH, ChordKind.MAJOR, ChordQuality.MAJOR),
    DOMINANT_SEVENTH(PERFECT_FIFTH, ChordKind.DOMINANT_7, ChordQuality.MAJOR, ChordQuality.MINOR),
    SUBDOMINANT(PERFECT_FOURTH, ChordKind.MAJOR, ChordQuality.MAJOR),
    SUPERTONIC(MAJOR_SECOND, ChordKind.MINOR, ChordQuality.MAJOR),
    SUPERTONIC_NINTH(MAJOR_SECOND, ChordKind.MINOR_9, ChordQuality.MAJOR),
    RELATIVE_MINOR(MAJOR_SIXTH, ChordKind.MINOR, ChordQuality.MAJOR),
    MEDIANT(MAJOR_THIRD, ChordKind.MINOR, ChordQuality.MAJOR),
    SUBDOMINANT_TO_MEDIANT(MAJOR_SEVENTH, { kind ->
        when {
            kind == ChordKind.MAJOR -> ChordKind.MINOR
            kind.quality in listOf(ChordQuality.MAJOR, ChordQuality.DOMINANT) || kind == ChordKind.MINOR_6 -> ChordKind.MINOR_7
            else -> null
        }
    }),
    BORROWED_SUBDOMINANT(PERFECT_FOURTH, ChordKind.MINOR, ChordQuality.MAJOR),
    PARALLEL_MINOR(UNISON, ChordKind.MINOR, ChordQuality.MAJOR),
    LYDIAN_SUPERTONIC(MAJOR_SECOND, ChordKind.MAJOR, ChordQuality.MAJOR),
    MIXOLYDIAN_DOMINANT(PERFECT_FIFTH, ChordKind.MINOR, ChordQuality.MAJOR),
    FLAT_SEVENTH(MINOR_SEVENTH, ChordKind.MAJOR, ChordQuality.MAJOR),
    FLAT_MEDIANT(MINOR_THIRD, ChordKind.MAJOR, ChordQuality.MAJOR, ChordQuality.DOMINANT),
    MAJOR_SUBMEDIANT(MAJOR_SIXTH, ChordKind.MAJOR, ChordQuality.MAJOR),
    BLUES_SUBDOMINANT(PERFECT_FOURTH, ChordKind.DOMINANT_7, ChordQuality.MAJOR),
    CHROMATIC_SUBMEDIANT(MINOR_SIXTH, ChordKind.MAJOR, ChordQuality.MAJOR),
    CHROMATIC_MEDIANT(MAJOR_THIRD, ChordKind.MAJOR, ChordQuality.MAJOR),
    HEXATONIC_POLE_OF_MAJOR(MINOR_SIXTH, ChordKind.MINOR, ChordQuality.MAJOR),
    TRITONE_SHIFT(AUGMENTED_FOURTH, ChordKind.MAJOR, ChordQuality.MAJOR),
    LEADING_HALF_DIMINISHED(MAJOR_SEVENTH, ChordKind.HALF_DIMINISHED_7, ChordQuality.MAJOR),
    TRITONE_HALF_DIMINISHED(AUGMENTED_FOURTH, ChordKind.HALF_DIMINISHED_7, ChordQuality.MAJOR),
    TURNAROUND_DIMINISHED(MINOR_THIRD, ChordKind.DIMINISHED_7, ChordQuality.MAJOR),

    RELATIVE_MAJOR(MINOR_THIRD, ChordKind.MAJOR, ChordQuality.MINOR),
    PICARDY_THIRD(UNISON, ChordKind.MAJOR, ChordQuality.MINOR),
    SUBMEDIANT_OF_MINOR(MINOR_SIXTH, ChordKind.MAJOR, ChordQuality.MINOR),
    SUBMEDIANT_SEVENTH_OF_MINOR(MINOR_SIXTH, ChordKind.MAJOR_7, ChordQuality.MINOR),
    SUBDOMINANT_OF_MINOR(PERFECT_FOURTH, ChordKind.MINOR, ChordQuality.MINOR),
    MINOR_DOMINANT(PERFECT_FIFTH, ChordKind.MINOR, ChordQuality.MINOR),
    SUBTONIC(MINOR_SEVENTH, ChordKind.MAJOR, ChordQuality.MINOR),
    SUPERTONIC_OF_MINOR(MAJOR_SECOND, ChordKind.HALF_DIMINISHED_7, ChordQuality.MINOR),
    DORIAN_SUBDOMINANT(PERFECT_FOURTH, ChordKind.MAJOR, ChordQuality.MINOR),
    DORIAN_NINTH(PERFECT_FOURTH, ChordKind.DOMINANT_9, ChordQuality.MINOR),
    NEAPOLITAN(MINOR_SECOND, ChordKind.MAJOR, ChordQuality.MINOR),
    TARNHELM(MINOR_SIXTH, ChordKind.MINOR, ChordQuality.MINOR),
    HEXATONIC_POLE_OF_MINOR(MAJOR_THIRD, ChordKind.MAJOR, ChordQuality.MINOR),
    MEDIANT_TO_SUPERTONIC(MINOR_SEVENTH, { it.takeIf { kind -> kind.quality == ChordQuality.MINOR } }),
    SUPERTONIC_TO_MINOR_SUBDOMINANT(MINOR_THIRD, { it.takeIf { kind -> kind.quality == ChordQuality.MINOR } }),
    MINOR_PLAGAL_CADENCE(PERFECT_FIFTH, ChordKind.MAJOR, ChordQuality.MINOR),
    MINOR_SUBDOMINANT_TO_DOMINANT(MAJOR_SECOND, ChordKind.MAJOR, ChordQuality.MINOR),
    HALF_DIMINISHED_BELOW(MAJOR_SIXTH, ChordKind.HALF_DIMINISHED_7, ChordQuality.MINOR),
    PASSING_DIMINISHED_DOWN(MAJOR_SEVENTH, ChordKind.DIMINISHED_7, ChordQuality.MINOR),

    DECEPTIVE_CADENCE(MAJOR_SECOND, ChordKind.MINOR, ChordQuality.DOMINANT),
    MINOR_DECEPTIVE_CADENCE(MINOR_SECOND, ChordKind.MAJOR, ChordQuality.DOMINANT),
    DOMINANT_CYCLE(PERFECT_FOURTH, ChordKind.DOMINANT_7, ChordQuality.DOMINANT),
    BLUES_FIVE_TO_FOUR(MINOR_SEVENTH, ChordKind.DOMINANT_7, ChordQuality.DOMINANT),
    TWO_FIVE(PERFECT_FOURTH, ChordKind.DOMINANT_7, ChordQuality.MINOR),
    MINOR_TWO_FIVE(PERFECT_FOURTH, ChordKind.DOMINANT_7, ChordKind.DIMINISHED, ChordKind.HALF_DIMINISHED_7),
    HALF_DIMINISHED_DESCENT(MAJOR_SEVENTH, ChordKind.MINOR_7, ChordKind.HALF_DIMINISHED_7),
    DOMINANT_TO_MEDIANT(MAJOR_SIXTH, ChordKind.MINOR_7, ChordQuality.DOMINANT),
    DOMINANT_TO_SUBDOMINANT(MINOR_SEVENTH, ChordKind.MAJOR, ChordQuality.DOMINANT),
    DOMINANT_TO_SUPERTONIC(UNISON, ChordKind.MINOR_7, ChordQuality.DOMINANT),
    BACK_TO_SUPERTONIC(PERFECT_FIFTH, ChordKind.MINOR_7, ChordQuality.DOMINANT),
    BIRD_CHANGES(AUGMENTED_FOURTH, ChordKind.MINOR_7, ChordQuality.DOMINANT),
    PASSING_DIMINISHED_UP(AUGMENTED_UNISON, ChordKind.DIMINISHED_7, ChordQuality.MAJOR, ChordQuality.MINOR, ChordQuality.DOMINANT),
    HOME_DOMINANT({ chords ->
        chords.take(1)
            .filter { it.kind.quality in listOf(ChordQuality.MAJOR, ChordQuality.MINOR, ChordQuality.DOMINANT) }
            .map { it.movedBy(PERFECT_FIFTH, ChordKind.DOMINANT_7) }
            .filterNot { it.isEnharmonicWith(chords.last()) }
    }),
    AUGMENTED_TO_MINOR(MAJOR_SIXTH, ChordKind.MINOR, ChordQuality.AUGMENTED),

    // 속7화음에 닿는 길. HOME_DOMINANT 보다 뒤에 있어야 처음 화음의 딸림7화음일 때 그 이름이 남는다.
    SUBDOMINANT_TO_DOMINANT(MAJOR_SECOND, ChordKind.DOMINANT_7, ChordQuality.MAJOR, ChordQuality.MINOR),
    DOMINANT_OF_SUBDOMINANT(UNISON, ChordKind.DOMINANT_7, ChordQuality.MAJOR, ChordQuality.MINOR),
    DOMINANT_OF_SUPERTONIC(MAJOR_SIXTH, ChordKind.DOMINANT_7, ChordQuality.MAJOR, ChordQuality.DOMINANT),
    DOMINANT_OF_SUBMEDIANT(MAJOR_THIRD, ChordKind.DOMINANT_7, ChordQuality.MAJOR),
    FLAT_SUBMEDIANT_TO_DOMINANT(MAJOR_SEVENTH, ChordKind.DOMINANT_7, ChordQuality.MAJOR),
    COLTRANE_CHANGES(MINOR_THIRD, ChordKind.DOMINANT_7, ChordQuality.MAJOR),
    MINOR_BLUES_SUBMEDIANT(MINOR_SIXTH, ChordKind.DOMINANT_7, ChordQuality.MINOR),
    TRITONE_TWO_FIVE(MAJOR_SEVENTH, ChordKind.DOMINANT_7, { it.quality == ChordQuality.MINOR || it == ChordKind.HALF_DIMINISHED_7 }),

    LINE_CLICHE(UNISON, { LINE_BELOW[it] }),
    TONIC_SUSPENSION(UNISON, ChordKind.SUS_4, ChordQuality.MAJOR, ChordQuality.MINOR),
    SUSPENDED_DOMINANT(PERFECT_FIFTH, ChordKind.SUS_4, ChordQuality.MAJOR),
    SUBDOMINANT_TO_SUSPENDED_DOMINANT(MAJOR_SECOND, ChordKind.DOMINANT_7_SUS_4, ChordQuality.MAJOR),
    SUSPENDED_TWO_FIVE(PERFECT_FOURTH, ChordKind.DOMINANT_7_SUS_4, ChordQuality.MINOR),

    NEAREST_MAJOR({ chords -> listOf(chords.last()).filter { it.kind.quality == null }.map { it.nearest(ChordKind.MAJOR) } }),
    NEAREST_MINOR({ chords -> listOf(chords.last()).filter { it.kind.quality == null }.map { it.nearest(ChordKind.MINOR) } }),
    PLANING_UP({ chords -> listOf(chords.last().movedBy(MAJOR_SECOND)) }),
    PLANING_DOWN({ chords -> listOf(chords.last().movedBy(MAJOR_SEVENTH)) }),
    PLANING_UP_SEMITONE({ chords -> listOf(chords.last().movedBy(MINOR_SECOND)) }),

    /** 아직 쓰지 않은 음으로만 된 3화음. 끝까지 이으면 열두 음을 한 번씩 쓰게 되는 것이 먼저다. */
    TWELVE_TONE({ chords ->
        val used = chords.flatMap { it.pitchClasses }.toSet()
        val (complete, stuck) = triadsOutside(used).upwardFrom(chords.first().root).partition { canFillTwelve(used + it.pitchClasses) }
        complete + stuck
    }),
    ;

    constructor(interval: Interval, kind: ChordKind, vararg from: ChordQuality) : this(interval, kind, { it.quality in from })

    constructor(interval: Interval, kind: ChordKind, vararg from: ChordKind) : this(interval, kind, { it in from })

    constructor(interval: Interval, kind: ChordKind, isFrom: (ChordKind) -> Boolean) :
        this({ chords -> listOf(chords.last()).filter { isFrom(it.kind) }.map { it.movedBy(interval, kind) } })

    /** [kindAfter] 는 앞 화음의 종류에 따라 닿는 종류고, 이 길로 갈 수 없으면 null 이다. */
    constructor(interval: Interval, kindAfter: (ChordKind) -> ChordKind?) :
        this({ chords -> chords.last().let { last -> listOfNotNull(kindAfter(last.kind)?.let { last.movedBy(interval, it) }) } })

    /** [chords] 뒤에 이 길로 갈 수 있는 화음. 나은 것부터 담고, 갈 수 없으면 비어 있다. */
    fun nextOf(chords: List<Chord>): List<Chord> = rule(chords)
}

/** 근음 위의 한 음만 한 걸음 내린 화음. */
private val LINE_BELOW = mapOf(
    ChordKind.MAJOR to ChordKind.MAJOR_7,
    ChordKind.MAJOR_7 to ChordKind.MAJOR_6,
    ChordKind.MINOR to ChordKind.MINOR_MAJOR_7,
    ChordKind.MINOR_MAJOR_7 to ChordKind.MINOR_7,
    ChordKind.MINOR_7 to ChordKind.MINOR_6,
)

private val TRIADS = PitchName.COMMON.flatMap { root ->
    listOf(ChordKind.MINOR, ChordKind.MAJOR).map { Chord(root, it).simplest }
}

private fun Chord.movedBy(interval: Interval, kind: ChordKind = this.kind) = Chord(root + interval, kind).simplest

private fun Chord.isMinorFourthOf(tonic: Chord) = isEnharmonicWith(tonic.movedBy(PERFECT_FOURTH, ChordKind.MINOR))

private fun triadsOutside(used: Set<Int>): List<Chord> = TRIADS.filter { triad -> triad.pitchClasses.none { it in used } }

private fun canFillTwelve(used: Set<Int>): Boolean =
    used.size == SEMITONES_PER_OCTAVE || triadsOutside(used).any { canFillTwelve(used + it.pitchClasses) }

/** 음을 가장 적게 움직여 닿는 [kind] 화음. */
private fun Chord.nearest(kind: ChordKind): Chord = TRIADS.filter { it.kind == kind }.upwardFrom(root).minBy { distanceTo(it) }

/** 나은 정도가 같은 화음이 여럿이어도, 앞의 화음들을 통째로 옮기면 고르는 화음도 같은 거리만큼 옮겨지게 한다. */
private fun List<Chord>.upwardFrom(root: PitchName): List<Chord> =
    sortedBy { (it.root.pitchClass - root.pitchClass).mod(SEMITONES_PER_OCTAVE) }
