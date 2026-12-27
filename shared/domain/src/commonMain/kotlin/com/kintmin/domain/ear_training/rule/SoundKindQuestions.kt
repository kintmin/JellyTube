package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.Meter
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.SoundKind
import com.kintmin.domain.ear_training.model.Tonality

/** 직접 만드는 연습에서 고르는 종류. */
val CUSTOM_PRACTICE_KINDS = listOf(SoundKind.INTERVAL, SoundKind.CHORD_KIND, SoundKind.MAJOR_DEGREE, SoundKind.MINOR_DEGREE)

/** 이 종류의 소리를 모두 묻는 것. */
val SoundKind.questions: LessonQuestions
    get() = when (this) {
        SoundKind.INTERVAL -> LessonQuestions.Intervals(EarTestLevel.BEGINNER, EarInterval.entries)
        SoundKind.CHORD_KIND -> LessonQuestions.ChordKinds(EarTestLevel.entries.flatMap { it.chordKinds }.distinct())
        SoundKind.MAJOR_DEGREE -> LessonQuestions.Pitches(PitchTest.RELATIVE_NOTE, Tonality.MAJOR)
        SoundKind.MINOR_DEGREE -> LessonQuestions.Pitches(PitchTest.RELATIVE_NOTE, Tonality.MINOR)
        SoundKind.CADENCE -> LessonQuestions.Cadences(EarTestLevel.ADVANCED, Tonality.MAJOR, Cadence.entries)
        SoundKind.METER -> LessonQuestions.Meters(EarTestLevel.ADVANCED, Meter.entries)
        SoundKind.MELODY_VARIATION -> LessonQuestions.MelodyVariations(MelodyVariation.entries)
    }

/**
 * 이 종류의 소리 가운데 [names] 만 묻는 것. [level] 은 두 음을 차례로 들려줄지 함께 들려줄지이고 음정에만 쓴다. 모르는 이름이
 * 있으면 null 이다. 빼고 되돌리면 고쳐 저장할 때 그 소리를 잃는다.
 */
fun SoundKind.questionsAsking(names: Collection<String>, level: EarTestLevel?): LessonQuestions? {
    val narrowed = questions.narrowedTo(names)
    if (narrowed.choiceNames?.size != names.size) return null
    return if (narrowed is LessonQuestions.Intervals) level?.let { narrowed.copy(level = it) } else narrowed
}
