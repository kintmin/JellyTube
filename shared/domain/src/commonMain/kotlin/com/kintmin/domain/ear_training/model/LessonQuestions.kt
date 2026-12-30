package com.kintmin.domain.ear_training.model

import com.kintmin.musictheory.ChordKind

/** 과가 묻는 것. 소리는 음감 테스트의 그 난이도처럼 내고, 보기를 따로 정한 것은 답이 그 안에서만 나온다. */
sealed interface LessonQuestions {

    /** 이것을 묻는 아케이드의 게임. 아케이드에서 묻지 않으면 null 이다. */
    val game: ArcadeGame?
        get() = when (this) {
            is ChordKinds -> ArcadeGame.CHORD_KIND
            is Intervals -> ArcadeGame.INTERVAL
            is Cadences, is ThreeChordCadences -> ArcadeGame.CADENCE
            is MelodyVariations -> ArcadeGame.MELODY_VARIATION
            is Meters -> ArcadeGame.METER
            is Pitches -> ArcadeGame.PITCH
            is MelodyChords -> ArcadeGame.MELODY_CHORD
            is Rhythms -> when (test) {
                RhythmTest.DRUMS -> ArcadeGame.DRUM_RHYTHM
                RhythmTest.MELODY -> ArcadeGame.MELODY_RHYTHM
            }
            is BassLines, is Progressions, is MelodyDictations -> null
        }

    /** 묻는 소리의 종류. 고른 답을 정답과 견줄 수 없는 문제면 null 이다. */
    val soundKind: SoundKind?
        get() = when (this) {
            is Intervals -> SoundKind.INTERVAL
            is ChordKinds -> SoundKind.CHORD_KIND
            is Pitches -> when {
                test != PitchTest.RELATIVE_NOTE -> null
                tonality == Tonality.MAJOR -> SoundKind.MAJOR_DEGREE
                else -> SoundKind.MINOR_DEGREE
            }
            is Cadences, is ThreeChordCadences -> SoundKind.CADENCE
            is Meters -> SoundKind.METER
            is MelodyVariations -> SoundKind.MELODY_VARIATION
            // 보기가 첫째와 둘째라는 자리일 뿐, 문제마다 다른 화음이다.
            is MelodyChords -> null
            is BassLines, is Progressions, is Rhythms, is MelodyDictations -> null
        }

    data class Intervals(val level: EarTestLevel, val choices: List<EarInterval>) : LessonQuestions

    data class ChordKinds(val choices: List<ChordKind>) : LessonQuestions

    /** 묻는 음은 [keys] 에서만 나온다. 고르는 건반은 [keys] 를 줄여도 그 조의 것 그대로다. */
    data class Pitches(val test: PitchTest, val tonality: Tonality, val keys: Set<Int> = tonality.keys) : LessonQuestions

    data class Cadences(val level: EarTestLevel, val tonality: Tonality, val choices: List<Cadence>) : LessonQuestions

    /** 으뜸화음에서 시작하는 세 화음이 어떻게 끝났는지. */
    data class ThreeChordCadences(val choices: List<Cadence>) : LessonQuestions

    data class BassLines(val tonality: Tonality) : LessonQuestions

    /** 앞에서 배운 [known] 에 [added] 를 더해 묻는다. 문제마다 [added] 가 하나는 든다. */
    data class Progressions(
        val tonality: Tonality,
        val known: List<ProgressionChord>,
        val added: List<ProgressionChord>,
    ) : LessonQuestions

    data class MelodyChords(val level: EarTestLevel) : LessonQuestions

    data class Meters(val level: EarTestLevel, val choices: List<Meter>) : LessonQuestions

    data class Rhythms(val test: RhythmTest, val level: EarTestLevel) : LessonQuestions

    data class MelodyVariations(val choices: List<MelodyVariation>) : LessonQuestions

    data class MelodyDictations(val level: EarTestLevel, val tonality: Tonality) : LessonQuestions
}
