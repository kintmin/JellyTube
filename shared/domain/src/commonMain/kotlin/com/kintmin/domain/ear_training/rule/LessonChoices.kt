package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.musictheory.ChordKind
import kotlin.math.abs

/** 정답이 될 수 있는 보기의 이름. 놓이는 차례이고 답한 기록의 이름과 같다. 여럿을 고르거나 칸을 채우는 문제면 null 이다. */
val LessonQuestions.choiceNames: List<String>?
    get() = when (this) {
        is LessonQuestions.Intervals -> choices.map { it.name }
        is LessonQuestions.ChordKinds -> choices.map { it.name }
        is LessonQuestions.Cadences -> choices.map { it.name }
        is LessonQuestions.ThreeChordCadences -> choices.map { it.name }
        is LessonQuestions.Meters -> choices.map { it.name }
        is LessonQuestions.MelodyVariations -> choices.map { it.name }
        is LessonQuestions.MelodyChords -> level.melodyChordAnswers.map { it.name }
        is LessonQuestions.Pitches -> if (test.isChord) null else keys.sorted().map { it.toString() }
        is LessonQuestions.BassLines,
        is LessonQuestions.Progressions,
        is LessonQuestions.Rhythms,
        is LessonQuestions.MelodyDictations,
        -> null
    }

/** 답을 [names] 로 줄인다. */
internal fun LessonQuestions.narrowedTo(names: Collection<String>): LessonQuestions = when (this) {
    is LessonQuestions.Intervals -> copy(choices = choices.filter { it.name in names })
    is LessonQuestions.ChordKinds -> copy(choices = choices.filter { it.name in names })
    is LessonQuestions.Cadences -> copy(choices = choices.filter { it.name in names })
    is LessonQuestions.ThreeChordCadences -> copy(choices = choices.filter { it.name in names })
    is LessonQuestions.Meters -> copy(choices = choices.filter { it.name in names })
    is LessonQuestions.MelodyVariations -> copy(choices = choices.filter { it.name in names })
    is LessonQuestions.Pitches -> copy(keys = keys.filter { it.toString() in names }.toSet())
    is LessonQuestions.MelodyChords,
    is LessonQuestions.BassLines,
    is LessonQuestions.Progressions,
    is LessonQuestions.Rhythms,
    is LessonQuestions.MelodyDictations,
    -> error("보기를 줄일 수 없다: $this")
}

/** 이 과에서 처음 나오는 보기. */
val EarLesson.newChoiceNames: List<String>
    get() {
        val learned = EarLesson.entries.take(ordinal)
            .filter { it.questions::class == questions::class }
            .flatMap { it.questions.choiceNames.orEmpty() }
        return questions.choiceNames.orEmpty() - learned.toSet()
    }

/**
 * 처음 나오는 보기마다 가장 비슷한 보기와 묶은 짝. 모두 섞기 전에 이 짝으로 익힌다. 보기가 둘뿐이거나, 건반이나 화음에서 맡은 자리를
 * 고르는 과에는 없다.
 */
val EarLesson.introductoryPairs: List<List<String>>
    get() {
        val names = questions.choiceNames.orEmpty()
        if (names.size <= 2 || questions is LessonQuestions.Pitches || questions is LessonQuestions.MelodyChords) return emptyList()
        return newChoiceNames.map { name -> setOf(name, questions.closestTo(name)) }.distinct().map { pair -> names.filter { it in pair } }
    }

private fun LessonQuestions.closestTo(name: String): String = when (this) {
    is LessonQuestions.Intervals -> choices.closestTo(name) { one, other -> abs(one.semitones - other.semitones) }
    is LessonQuestions.ChordKinds -> choices.closestTo(name, ::distanceBetween)
    is LessonQuestions.Meters -> choices.closestTo(name) { one, other -> abs(one.eighthsPerBar - other.eighthsPerBar) }
    is LessonQuestions.MelodyVariations -> choices.closestTo(name) { one, other -> if (one.changes == other.changes) 0 else 1 }
    // 으뜸음으로 돌아오는 바른마침이 맨 앞에 있고, 다른 끝맺음은 그것과 어떻게 다른지로 알아듣는다.
    is LessonQuestions.Cadences -> choices.closestTo(name) { _, _ -> 0 }
    is LessonQuestions.ThreeChordCadences -> choices.closestTo(name) { _, _ -> 0 }
    else -> error("보기마다 견줄 소리가 없다: $this")
}

/** 거리가 같으면 앞에 놓인 것이다. */
private fun <T : Enum<T>> List<T>.closestTo(name: String, distance: (T, T) -> Int): String {
    val choice = first { it.name == name }
    return (this - choice).minBy { distance(choice, it) }.name
}

/** 음의 수가 같은 화음끼리 가깝고, 그다음은 맞대어 본 음들이 적게 떨어진 것이 가깝다. */
private fun distanceBetween(one: ChordKind, other: ChordKind): Int {
    val shifts = one.voicing.zip(other.voicing) { a, b -> abs(a.semitones - b.semitones) }
    return abs(one.voicing.size - other.voicing.size) * SIZE_WEIGHT + shifts.sum()
}

/** 맞댄 음의 거리를 다 더해도 닿지 않는 값. */
private const val SIZE_WEIGHT = 100

private enum class Changed { NOTHING, PITCH, LENGTH }

private val MelodyVariation.changes: Changed
    get() = when (this) {
        MelodyVariation.SAME -> Changed.NOTHING
        MelodyVariation.MOVED, MelodyVariation.ENDING, MelodyVariation.INVERTED -> Changed.PITCH
        MelodyVariation.RHYTHM, MelodyVariation.STRETCHED -> Changed.LENGTH
    }
