package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.rule.soundOfChoice
import com.kintmin.presentation.ui.ear_training.common.MissedSound
import com.kintmin.presentation.ui.ear_training.common.MissedSounds
import com.kintmin.presentation.ui.ear_training.common.question.AskedQuestion
import com.kintmin.presentation.ui.ear_training.common.question.answerNames
import com.kintmin.presentation.ui.ear_training.training.nameOf
import com.kintmin.presentation.ui.ear_training.training.soundFromTonicTo

/** 틀린 문제에서 견줘 들을 정답과 고른 답. 여럿을 고르거나 칸을 채우는 문제는 두 소리로 말할 수 없어 null 이다. */
internal fun AskedQuestion.missedSounds(questions: LessonQuestions): MissedSounds? {
    val names = answerNames
    val (answer, chosen) = when (this) {
        is AskedQuestion.Choice -> listOf(state.question.answerIndex, state.chosen ?: return null).map(state.question::soundOfChoice)
        is AskedQuestion.Pitch ->
            if (state.test.isChord) return null else (state.question.answer + state.chosenKeys).map(state.question::soundFromTonicTo)

        is AskedQuestion.BassLine, is AskedQuestion.Progression, is AskedQuestion.Rhythm, is AskedQuestion.Dictation -> return null
    }
    return MissedSounds(
        answer = MissedSound(questions.nameOf(names.answer), answer),
        chosen = MissedSound(questions.nameOf(names.chosen), chosen),
    )
}
