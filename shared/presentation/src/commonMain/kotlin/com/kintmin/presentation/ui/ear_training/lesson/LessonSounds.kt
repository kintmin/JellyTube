package com.kintmin.presentation.ui.ear_training.lesson

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.rule.choiceNames
import com.kintmin.domain.ear_training.rule.newChoiceNames
import com.kintmin.domain.ear_training.rule.nextProgressionQuestion
import com.kintmin.domain.ear_training.rule.soundOfChord
import com.kintmin.presentation.ui.ear_training.common.ChoiceText
import com.kintmin.presentation.ui.ear_training.common.textIn
import com.kintmin.presentation.ui.ear_training.training.choiceSounds
import com.kintmin.presentation.ui.ear_training.training.choiceTexts

/** 풀기 전에 견줘 들어 보는 소리 하나. [isNew] 면 이 과에서 처음 배운다. */
internal data class LessonSoundText(val text: ChoiceText, val isNew: Boolean)

/** 풀기 전에 견줘 들어 볼 소리. 건반에서 듣는 과와, 보기에 정해진 소리가 없는 과에는 없다. */
internal val EarLesson.soundTexts: List<LessonSoundText>
    get() = when (val questions = questions) {
        is LessonQuestions.Progressions ->
            questions.chords.map { LessonSoundText(text = it.textIn(questions.tonality), isNew = it in questions.added) }
        is LessonQuestions.Pitches, is LessonQuestions.MelodyChords -> emptyList()
        else -> {
            val newNames = newChoiceNames
            questions.choiceNames.orEmpty().zip(questions.choiceTexts) { name, text -> LessonSoundText(text, isNew = name in newNames) }
        }
    }

/** [soundTexts] 와 같은 차례의 소리. */
internal fun EarLesson.sounds(): List<EarTestSound> = when (val questions = questions) {
    is LessonQuestions.Progressions -> {
        val question = nextProgressionQuestion(questions.tonality, questions.known, questions.added, previous = null)
        questions.chords.map { EarTestSound(score = question.soundOfChord(it), leadInMs = 0) }
    }
    else -> if (soundTexts.isEmpty()) emptyList() else questions.choiceSounds()
}

private val LessonQuestions.Progressions.chords get() = (known + added).sorted()
