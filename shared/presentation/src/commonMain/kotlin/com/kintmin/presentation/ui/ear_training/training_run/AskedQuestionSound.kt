package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.rule.bassLineKeys
import com.kintmin.domain.ear_training.rule.keysIn
import com.kintmin.domain.ear_training.rule.sound
import com.kintmin.domain.ear_training.rule.soundFromTonic
import com.kintmin.domain.ear_training.rule.soundOf
import com.kintmin.domain.ear_training.rule.soundOfChoice
import com.kintmin.domain.ear_training.rule.soundOfChord
import com.kintmin.domain.ear_training.rule.soundOfComparison
import com.kintmin.domain.ear_training.rule.soundOfKey
import com.kintmin.domain.ear_training.rule.soundOfQuestion
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnAnswer
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickChoice
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickChord
import com.kintmin.presentation.ui.ear_training.training_run.TrainingRunIntent.OnClickKey

/** [part] 의 소리. 틀렸으면 풀이는 고른 답 다음에 정답을 들려준다. */
internal fun AskedQuestion.soundOf(part: EarTestPart): EarTestSound {
    val comparesAnswer = part == EarTestPart.SOLUTION && !state.isCorrect
    return when (this) {
        is AskedQuestion.Choice -> {
            val question = state.question
            val chosen = state.chosen
            when {
                comparesAnswer && chosen != null -> question.soundOfComparison(chosen)
                part == EarTestPart.WHOLE && question is ChoiceQuestion.Cadences && state.leadInTonality != null ->
                    question.question.soundOf(EarTestPart.WHOLE, chosen = null)
                else -> question.soundOfQuestion(fromTonic = false)
            }
        }

        is AskedQuestion.Pitch ->
            if (comparesAnswer) state.question.soundOfComparison(state.chosenKeys) else state.question.soundOf(part)

        is AskedQuestion.BassLine ->
            if (comparesAnswer) state.question.soundOfComparison(state.chosenKeys.filterNotNull()) else state.question.soundOf(part)

        is AskedQuestion.Progression ->
            if (comparesAnswer) state.question.soundOfComparison(state.chosenChords.filterNotNull()) else state.question.soundOf(part)

        is AskedQuestion.Rhythm -> if (comparesAnswer) state.question.soundOfComparison(state.chosenHits) else state.question.sound

        is AskedQuestion.Dictation -> when (part) {
            EarTestPart.WHOLE -> state.question.soundFromTonic
            EarTestPart.QUESTION -> state.question.sound
            EarTestPart.SOLUTION -> state.question.soundOfComparison(state.chosen)
        }
    }
}

/** 채점한 뒤 누른 보기의 소리. 소리가 없는 자리면 null 이다. */
internal fun AskedQuestion.soundOf(answer: OnAnswer): MelodyScore? = when {
    this is AskedQuestion.Choice && answer is OnClickChoice -> state.question.soundOfChoice(answer.index).score
    this is AskedQuestion.Pitch && answer is OnClickKey ->
        if (answer.key in state.test.keysIn(state.question.tonality)) state.question.soundOfKey(answer.key) else null

    this is AskedQuestion.BassLine && answer is OnClickKey ->
        if (answer.key in state.question.tonality.bassLineKeys) state.question.soundOfKey(answer.key) else null

    this is AskedQuestion.Progression && answer is OnClickChord -> state.question.soundOfChord(answer.chord)
    else -> null
}
