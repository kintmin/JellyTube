package com.kintmin.domain.ear_training.model

import com.kintmin.domain.ear_training.model.EarInterval.MAJOR_SEVENTH
import com.kintmin.domain.ear_training.model.EarInterval.MAJOR_SIXTH
import com.kintmin.domain.ear_training.model.EarInterval.MAJOR_THIRD
import com.kintmin.domain.ear_training.model.EarInterval.MINOR_SEVENTH
import com.kintmin.domain.ear_training.model.EarInterval.MINOR_SIXTH
import com.kintmin.domain.ear_training.model.EarInterval.MINOR_THIRD
import com.kintmin.domain.ear_training.model.EarInterval.OCTAVE
import com.kintmin.domain.ear_training.model.EarInterval.PERFECT_FIFTH
import com.kintmin.domain.ear_training.model.EarInterval.PERFECT_FOURTH
import com.kintmin.domain.ear_training.model.EarInterval.TRITONE
import com.kintmin.domain.ear_training.model.EarLessonTrack.CHORD
import com.kintmin.domain.ear_training.model.EarLessonTrack.DEGREE
import com.kintmin.domain.ear_training.model.EarLessonTrack.HARMONY
import com.kintmin.domain.ear_training.model.EarLessonTrack.INTERVAL
import com.kintmin.domain.ear_training.model.EarLessonTrack.MELODY
import com.kintmin.domain.ear_training.model.EarLessonTrack.RHYTHM
import com.kintmin.domain.ear_training.model.EarTestLevel.ADVANCED
import com.kintmin.domain.ear_training.model.EarTestLevel.BEGINNER
import com.kintmin.domain.ear_training.model.EarTestLevel.INTERMEDIATE
import com.kintmin.domain.ear_training.model.LessonQuestions.BassLines
import com.kintmin.domain.ear_training.model.LessonQuestions.Cadences
import com.kintmin.domain.ear_training.model.LessonQuestions.ChordKinds
import com.kintmin.domain.ear_training.model.LessonQuestions.Intervals
import com.kintmin.domain.ear_training.model.LessonQuestions.MelodyChords
import com.kintmin.domain.ear_training.model.LessonQuestions.MelodyDictations
import com.kintmin.domain.ear_training.model.LessonQuestions.MelodyVariations
import com.kintmin.domain.ear_training.model.LessonQuestions.Meters
import com.kintmin.domain.ear_training.model.LessonQuestions.Pitches
import com.kintmin.domain.ear_training.model.LessonQuestions.Progressions
import com.kintmin.domain.ear_training.model.LessonQuestions.Rhythms
import com.kintmin.domain.ear_training.model.LessonQuestions.ThreeChordCadences
import com.kintmin.domain.ear_training.model.Tonality.MAJOR
import com.kintmin.domain.ear_training.model.Tonality.MINOR
import com.kintmin.musictheory.ChordKind

private val THIRDS = listOf(MINOR_THIRD, MAJOR_THIRD)

private val MAJOR_AND_MINOR = listOf(ChordKind.MAJOR, ChordKind.MINOR)
private val SEVENTHS = listOf(ChordKind.MAJOR_7, ChordKind.DOMINANT_7, ChordKind.MINOR_7)

private val PRIMARY_CHORDS = listOf(ProgressionChord.ONE, ProgressionChord.FOUR, ProgressionChord.FIVE)
private val SECONDARY_CHORDS = listOf(ProgressionChord.TWO, ProgressionChord.THREE, ProgressionChord.SIX)
private val DIATONIC_CHORDS = PRIMARY_CHORDS + SECONDARY_CHORDS
private val INVERTED_CHORDS = listOf(ProgressionChord.ONE_INVERTED, ProgressionChord.FIVE_INVERTED)
private val SEVENTH_CHORDS = listOf(ProgressionChord.TWO_SEVENTH, ProgressionChord.FIVE_SEVENTH)
private val SECONDARY_DOMINANTS = listOf(ProgressionChord.FIVE_OF_FIVE, ProgressionChord.FIVE_OF_SIX)
private val MINOR_KEY_CHORDS =
    listOf(ProgressionChord.MINOR_KEY_ONE, ProgressionChord.MINOR_KEY_FOUR, ProgressionChord.FIVE, ProgressionChord.MINOR_KEY_SIX)
private val MINOR_KEY_LATER_CHORDS = listOf(
    ProgressionChord.MINOR_KEY_THREE,
    ProgressionChord.MINOR_KEY_ONE_INVERTED,
    ProgressionChord.FIVE_INVERTED,
    ProgressionChord.MINOR_KEY_TWO_SEVENTH,
    ProgressionChord.FIVE_SEVENTH,
)

/**
 * 배우는 차례로 놓은 과. 차례는 RCM 과 ABRSM 의 급수, AP 음악 이론의 단원을 따른다. [stage] 는 1부터 센다.
 *
 * 이름이 기록에 그대로 저장되므로 있던 것의 이름을 바꾸면 그 과에서 답한 기록을 잃는다.
 */
enum class EarLesson(val stage: Int, val track: EarLessonTrack, val questions: LessonQuestions) {
    INTERVAL_THIRD(1, INTERVAL, Intervals(BEGINNER, THIRDS)),
    INTERVAL_FIFTH(1, INTERVAL, Intervals(BEGINNER, THIRDS + PERFECT_FIFTH)),
    CHORD_TRIAD(1, CHORD, ChordKinds(MAJOR_AND_MINOR)),
    DEGREE_MAJOR(1, DEGREE, Pitches(PitchTest.RELATIVE_NOTE, MAJOR)),
    METER_THREE_FOUR(1, RHYTHM, Meters(BEGINNER, listOf(Meter.FOUR, Meter.THREE))),
    RHYTHM_EIGHTH(1, RHYTHM, Rhythms(RhythmTest.DRUMS, BEGINNER)),
    VARIATION_ENDING_RHYTHM(
        1,
        MELODY,
        MelodyVariations(listOf(MelodyVariation.SAME, MelodyVariation.ENDING, MelodyVariation.RHYTHM)),
    ),

    INTERVAL_FOURTH(2, INTERVAL, Intervals(BEGINNER, THIRDS + PERFECT_FOURTH + PERFECT_FIFTH)),
    INTERVAL_OCTAVE(2, INTERVAL, Intervals(BEGINNER, THIRDS + PERFECT_FOURTH + PERFECT_FIFTH + OCTAVE)),
    DEGREE_MINOR(2, DEGREE, Pitches(PitchTest.RELATIVE_NOTE, MINOR)),
    METER_SIX_EIGHT(2, RHYTHM, Meters(BEGINNER, listOf(Meter.FOUR, Meter.THREE, Meter.SIX_EIGHT))),
    RHYTHM_MELODY(2, RHYTHM, Rhythms(RhythmTest.MELODY, BEGINNER)),
    DICTATION_STEP(2, MELODY, MelodyDictations(BEGINNER, MAJOR)),

    INTERVAL_SIXTH(
        3,
        INTERVAL,
        Intervals(INTERMEDIATE, THIRDS + PERFECT_FOURTH + PERFECT_FIFTH + MINOR_SIXTH + MAJOR_SIXTH + OCTAVE),
    ),
    INTERVAL_SECOND(3, INTERVAL, Intervals(INTERMEDIATE, EarInterval.entries - TRITONE - MINOR_SEVENTH - MAJOR_SEVENTH)),
    CHORD_DOMINANT_SEVENTH(3, CHORD, ChordKinds(MAJOR_AND_MINOR + ChordKind.DOMINANT_7)),
    CHORD_DIMINISHED_SEVENTH(3, CHORD, ChordKinds(MAJOR_AND_MINOR + ChordKind.DOMINANT_7 + ChordKind.DIMINISHED_7)),
    THREE_CHORDS(3, HARMONY, ThreeChordCadences(listOf(Cadence.AUTHENTIC, Cadence.PLAGAL))),
    CADENCE_HALF(3, HARMONY, Cadences(BEGINNER, MAJOR, listOf(Cadence.AUTHENTIC, Cadence.HALF))),
    RHYTHM_SIXTEENTH(3, RHYTHM, Rhythms(RhythmTest.DRUMS, INTERMEDIATE)),
    DICTATION_LEAP(3, MELODY, MelodyDictations(INTERMEDIATE, MAJOR)),

    INTERVAL_SEVENTH(4, INTERVAL, Intervals(INTERMEDIATE, EarInterval.entries - TRITONE)),
    INTERVAL_TRITONE(4, INTERVAL, Intervals(INTERMEDIATE, EarInterval.entries)),
    CHORD_DIMINISHED_AUGMENTED(4, CHORD, ChordKinds(MAJOR_AND_MINOR + ChordKind.DIMINISHED + ChordKind.AUGMENTED)),
    CHORD_SUSPENDED(
        4,
        CHORD,
        ChordKinds(MAJOR_AND_MINOR + ChordKind.DIMINISHED + ChordKind.AUGMENTED + ChordKind.SUS_4),
    ),
    DEGREE_CHORD(4, DEGREE, Pitches(PitchTest.RELATIVE_CHORD, MAJOR)),
    THREE_CHORDS_HALF(4, HARMONY, ThreeChordCadences(listOf(Cadence.AUTHENTIC, Cadence.PLAGAL, Cadence.HALF))),
    CADENCE_DECEPTIVE(
        4,
        HARMONY,
        Cadences(INTERMEDIATE, MAJOR, listOf(Cadence.AUTHENTIC, Cadence.HALF, Cadence.DECEPTIVE)),
    ),
    BASS_LINE(4, HARMONY, BassLines(MAJOR)),
    PROGRESSION_PRIMARY(4, HARMONY, Progressions(MAJOR, known = emptyList(), added = PRIMARY_CHORDS)),
    CHORD_TONE(4, HARMONY, MelodyChords(ADVANCED)),
    RHYTHM_MELODY_SIXTEENTH(4, RHYTHM, Rhythms(RhythmTest.MELODY, INTERMEDIATE)),
    RHYTHM_DRUMS(4, RHYTHM, Rhythms(RhythmTest.DRUMS, ADVANCED)),
    VARIATION_MOVED(4, MELODY, MelodyVariations(MelodyVariation.entries - MelodyVariation.SAME)),
    DICTATION_MINOR(4, MELODY, MelodyDictations(INTERMEDIATE, MINOR)),
    DICTATION_TWO_BARS(4, MELODY, MelodyDictations(ADVANCED, MAJOR)),

    INTERVAL_TOGETHER(5, INTERVAL, Intervals(ADVANCED, EarInterval.entries)),
    CHORD_MAJOR_MINOR_SEVENTH(5, CHORD, ChordKinds(SEVENTHS)),
    CHORD_HALF_DIMINISHED(5, CHORD, ChordKinds(SEVENTHS + ChordKind.HALF_DIMINISHED_7 + ChordKind.DIMINISHED_7)),
    CADENCE_PLAGAL(5, HARMONY, Cadences(ADVANCED, MAJOR, Cadence.entries)),
    CADENCE_MINOR(5, HARMONY, Cadences(ADVANCED, MINOR, Cadence.entries)),
    BASS_LINE_MINOR(5, HARMONY, BassLines(MINOR)),
    PROGRESSION_DIATONIC(5, HARMONY, Progressions(MAJOR, known = PRIMARY_CHORDS, added = SECONDARY_CHORDS)),
    PROGRESSION_SEVENTH(5, HARMONY, Progressions(MAJOR, known = DIATONIC_CHORDS, added = INVERTED_CHORDS + SEVENTH_CHORDS)),
    PROGRESSION_SECONDARY(
        5,
        HARMONY,
        Progressions(MAJOR, known = DIATONIC_CHORDS + INVERTED_CHORDS + SEVENTH_CHORDS, added = SECONDARY_DOMINANTS),
    ),
    PROGRESSION_MINOR(5, HARMONY, Progressions(MINOR, known = emptyList(), added = MINOR_KEY_CHORDS)),
    PROGRESSION_MINOR_SEVENTH(5, HARMONY, Progressions(MINOR, known = MINOR_KEY_CHORDS, added = MINOR_KEY_LATER_CHORDS)),
    MELODY_OVER_CHORD(5, HARMONY, MelodyChords(BEGINNER)),
    METER_FIVE_SEVEN(5, RHYTHM, Meters(ADVANCED, Meter.entries)),
    DICTATION_MINOR_TWO_BARS(5, MELODY, MelodyDictations(ADVANCED, MINOR)),
}
