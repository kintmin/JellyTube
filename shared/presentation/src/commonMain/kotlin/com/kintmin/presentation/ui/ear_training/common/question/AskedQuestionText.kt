package com.kintmin.presentation.ui.ear_training.common.question

import com.kintmin.domain.ear_training.rule.BASS_LINE_LENGTH
import com.kintmin.domain.ear_training.rule.PROGRESSION_LENGTH
import com.kintmin.presentation.ui.ear_training.bass_line_test.statusDescription
import com.kintmin.presentation.ui.ear_training.bass_line_test.statusTitle
import com.kintmin.presentation.ui.ear_training.bass_line_test.steps
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.statusDescription
import com.kintmin.presentation.ui.ear_training.melody_dictation_test.statusTitle
import com.kintmin.presentation.ui.ear_training.pitch_test.statusDescription
import com.kintmin.presentation.ui.ear_training.pitch_test.statusTitle
import com.kintmin.presentation.ui.ear_training.pitch_test.steps
import com.kintmin.presentation.ui.ear_training.progression_test.statusDescription
import com.kintmin.presentation.ui.ear_training.progression_test.statusTitle
import com.kintmin.presentation.ui.ear_training.progression_test.steps
import com.kintmin.presentation.ui.ear_training.rhythm_test.statusDescription
import com.kintmin.presentation.ui.ear_training.rhythm_test.statusTitle

internal val AskedQuestion.statusTitle: String
    get() = when (this) {
        is AskedQuestion.Choice -> state.statusTitle
        is AskedQuestion.Pitch -> state.statusTitle
        is AskedQuestion.BassLine -> state.statusTitle
        is AskedQuestion.Progression -> state.statusTitle
        is AskedQuestion.Rhythm -> state.statusTitle
        is AskedQuestion.Dictation -> state.statusTitle
    }

/** [task] 는 무엇을 듣고 어떻게 답하는지이고, [isSpoken] 이면 화면 낭독기가 읽을 글이다. */
internal fun AskedQuestion.statusDescriptionOf(task: String, isSpoken: Boolean): String = when (this) {
    is AskedQuestion.Choice -> if (state.phase == Phase.READY) task else state.statusDescriptionOf(isSpoken)
    is AskedQuestion.Pitch -> state.statusDescription
    is AskedQuestion.BassLine -> if (state.phase == Phase.GRADED && !state.isCorrect) {
        "${BASS_LINE_LENGTH}개 중 ${state.hitCount}개를 맞혔습니다.\n" +
            "고른 음을 먼저, 정답을 나중에 들려줍니다. 건반을 눌러 소리를 견줘 보세요."
    } else {
        state.statusDescription
    }

    is AskedQuestion.Progression -> when {
        state.phase == Phase.READY -> task
        state.phase == Phase.GRADED && !state.isCorrect ->
            "${PROGRESSION_LENGTH}개 중 ${state.hitCount}개를 맞혔습니다.\n" +
                "고른 화음을 먼저, 정답을 나중에 들려줍니다. 화음을 눌러 소리를 견줘 보세요."

        else -> state.statusDescription
    }

    is AskedQuestion.Rhythm -> state.statusDescription
    is AskedQuestion.Dictation -> state.statusDescription
}

internal val AskedQuestion.steps: ListeningSteps?
    get() = when (this) {
        is AskedQuestion.Choice -> state.steps
        is AskedQuestion.Pitch -> state.steps
        is AskedQuestion.BassLine -> state.steps
        is AskedQuestion.Progression -> state.steps
        is AskedQuestion.Rhythm, is AskedQuestion.Dictation -> null
    }
