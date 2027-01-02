package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestLevel.BEGINNER
import com.kintmin.domain.ear_training.model.LessonQuestions.ChordKinds
import com.kintmin.domain.ear_training.model.LessonQuestions.Intervals
import com.kintmin.domain.ear_training.model.LessonQuestions.MelodyChords
import com.kintmin.domain.ear_training.model.LessonQuestions.MelodyVariations
import com.kintmin.domain.ear_training.model.LessonQuestions.Meters
import com.kintmin.domain.ear_training.model.LessonQuestions.Pitches
import com.kintmin.domain.ear_training.model.LessonQuestions.Rhythms
import com.kintmin.domain.ear_training.model.LessonQuestions.ThreeChordCadences
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.musictheory.ChordKind
import kotlin.random.Random

/** 섞어서 한 판에서 함께 섞는 스테이지의 수. */
private const val SHUFFLED_TOGETHER = 6

private val MAJOR_NOTES = Pitches(PitchTest.RELATIVE_NOTE, Tonality.MAJOR)
private val MINOR_NOTES = Pitches(PitchTest.RELATIVE_NOTE, Tonality.MINOR)

/** 쉬운 것부터 놓는다. 처음 [SHUFFLED_TOGETHER] 개는 모두 다른 게임이라, 섞어서 한 판을 그 가운데 무엇으로든 시작할 수 있다. */
private val STAGES = listOf(
    ArcadeStage(EarLesson.CHORD_TRIAD, ChordKinds(listOf(ChordKind.MAJOR, ChordKind.MINOR))),
    ArcadeStage(EarLesson.INTERVAL_OCTAVE, Intervals(BEGINNER, listOf(EarInterval.MINOR_THIRD, EarInterval.OCTAVE))),
    ArcadeStage(EarLesson.VARIATION_ENDING_RHYTHM, MelodyVariations(listOf(MelodyVariation.SAME, MelodyVariation.ENDING))),
    ArcadeStage(EarLesson.THREE_CHORDS_HALF, ThreeChordCadences(listOf(Cadence.AUTHENTIC, Cadence.HALF))),
    ArcadeStage(EarLesson.DEGREE_MAJOR, MAJOR_NOTES, keepsTonic = true),
    ArcadeStage(EarLesson.METER_THREE_FOUR, Meters(BEGINNER, listOf(Meter.THREE, Meter.FOUR))),
    ArcadeStage(EarLesson.CHORD_DIMINISHED_AUGMENTED, ChordKinds(listOf(ChordKind.MAJOR, ChordKind.DIMINISHED))),
    ArcadeStage(EarLesson.RHYTHM_EIGHTH, Rhythms(RhythmTest.DRUMS, BEGINNER)),
    ArcadeStage(EarLesson.INTERVAL_FIFTH, Intervals(BEGINNER, listOf(EarInterval.MAJOR_THIRD, EarInterval.PERFECT_FIFTH))),
    ArcadeStage(EarLesson.MELODY_OVER_CHORD, MelodyChords(BEGINNER)),
    ArcadeStage(EarLesson.VARIATION_ENDING_RHYTHM, MelodyVariations(listOf(MelodyVariation.SAME, MelodyVariation.RHYTHM))),
    ArcadeStage(EarLesson.DEGREE_MAJOR, MAJOR_NOTES),
    ArcadeStage(EarLesson.CHORD_DIMINISHED_AUGMENTED, ChordKinds(listOf(ChordKind.MAJOR, ChordKind.AUGMENTED))),
    ArcadeStage(EarLesson.INTERVAL_FOURTH, Intervals(BEGINNER, listOf(EarInterval.PERFECT_FOURTH, EarInterval.PERFECT_FIFTH))),
    ArcadeStage(EarLesson.CADENCE_DECEPTIVE, ThreeChordCadences(listOf(Cadence.AUTHENTIC, Cadence.DECEPTIVE))),
    ArcadeStage(EarLesson.RHYTHM_MELODY, Rhythms(RhythmTest.MELODY, BEGINNER)),
    ArcadeStage(EarLesson.METER_SIX_EIGHT, Meters(BEGINNER, listOf(Meter.THREE, Meter.SIX_EIGHT))),
    ArcadeStage(EarLesson.CHORD_MAJOR_MINOR_SEVENTH, ChordKinds(listOf(ChordKind.MAJOR_7, ChordKind.DOMINANT_7))),
    ArcadeStage(EarLesson.INTERVAL_THIRD, Intervals(BEGINNER, listOf(EarInterval.MINOR_THIRD, EarInterval.MAJOR_THIRD))),
    ArcadeStage(EarLesson.DEGREE_MINOR, MINOR_NOTES, keepsTonic = true),
    ArcadeStage(EarLesson.VARIATION_MOVED, MelodyVariations(listOf(MelodyVariation.MOVED, MelodyVariation.INVERTED))),
    ArcadeStage(EarLesson.CHORD_MAJOR_MINOR_SEVENTH, ChordKinds(listOf(ChordKind.MINOR_7, ChordKind.DOMINANT_7))),
    ArcadeStage(EarLesson.METER_FIVE_SEVEN, Meters(BEGINNER, listOf(Meter.FOUR, Meter.FIVE))),
    ArcadeStage(EarLesson.INTERVAL_SECOND, Intervals(BEGINNER, listOf(EarInterval.MINOR_SECOND, EarInterval.MAJOR_SECOND))),
    ArcadeStage(EarLesson.THREE_CHORDS, ThreeChordCadences(listOf(Cadence.AUTHENTIC, Cadence.PLAGAL))),
    ArcadeStage(EarLesson.CHORD_HALF_DIMINISHED, ChordKinds(listOf(ChordKind.HALF_DIMINISHED_7, ChordKind.DIMINISHED_7))),
)

/** [game] 하나로 하는 한 판의 차례. */
fun arcadeStagesOf(game: ArcadeGame): List<ArcadeStage> = STAGES.filter { it.game == game }

/** 섞어서 한 판의 차례. 비슷하게 어려운 것끼리만 섞어 쉬운 것이 먼저 나오고, 같은 게임은 잇따르지 않는다. */
fun mixedArcadeStages(random: Random): List<ArcadeStage> =
    generateSequence { STAGES.chunked(SHUFFLED_TOGETHER).flatMap { it.shuffled(random) } }
        .first { stages -> stages.zipWithNext().none { (stage, next) -> stage.game == next.game } }
