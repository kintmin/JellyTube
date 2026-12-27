package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.rule.nextChoiceQuestion
import com.kintmin.domain.ear_training.rule.nextPitchQuestion
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfChoice

/** 하나를 고르는 보기마다 내는 소리. [choiceTexts] 와 같은 차례이고, 서로 견줄 수 있게 보기만 다르고 나머지는 같다. */
internal fun LessonQuestions.choiceSounds(): List<EarTestSound> {
    if (this is LessonQuestions.Pitches) {
        val question = nextPitchQuestion(this, previous = null)
        // 으뜸음에서 얼마나 떨어졌는지로 알아듣는 음이라, 음만 울려서는 견줄 수 없다.
        return keys.sorted().map { question.copy(midis = listOf(question.midiOf(it))).soundOf(EarTestPart.WHOLE) }
    }
    val question = nextChoiceQuestion(this, previous = null)
    return question.choiceNames.indices.map(question::soundOfChoice)
}
