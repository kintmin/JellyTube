package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.BASS_LINE_LENGTH
import com.kintmin.domain.ear_training.rule.PROGRESSION_LENGTH
import com.kintmin.domain.ear_training.rule.TrainingRun
import com.kintmin.domain.ear_training.rule.goal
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
import com.kintmin.presentation.ui.ear_training.training.kindName
import com.kintmin.presentation.ui.ear_training.training.passText
import com.kintmin.presentation.ui.ear_training.training.text

/** 둘 중에 고르기를 거친 과만 '섞어서' 라고 부른다. */
private val TrainingRunUiState.isMixing: Boolean get() = run.scoredResults.size < run.results.size && !isIntroductory

internal val TrainingRunUiState.stepName: String
    get() = when {
        run.task !is TrainingTask.Lesson -> run.task.kindName
        isIntroductory -> "둘 중에 고르기"
        isMixing -> "섞어서 고르기"
        else -> "연습"
    }

internal val TrainingRunUiState.statusTitle: String
    get() = when (val asked = asked) {
        is AskedQuestion.Choice -> asked.state.statusTitle
        is AskedQuestion.Pitch -> asked.state.statusTitle
        is AskedQuestion.BassLine -> asked.state.statusTitle
        is AskedQuestion.Progression -> asked.state.statusTitle
        is AskedQuestion.Rhythm -> asked.state.statusTitle
        is AskedQuestion.Dictation -> asked.state.statusTitle
    }

/** [isSpoken] 이면 화면 낭독기가 읽을 글이다. */
internal fun TrainingRunUiState.statusDescriptionOf(isSpoken: Boolean): String {
    val description = when (val asked = asked) {
        is AskedQuestion.Choice ->
            if (asked.state.phase == Phase.READY) run.task.lesson.text.task else asked.state.statusDescriptionOf(isSpoken)

        is AskedQuestion.Pitch -> asked.state.statusDescription
        is AskedQuestion.BassLine -> if (asked.state.phase == Phase.GRADED && !asked.state.isCorrect) {
            "${BASS_LINE_LENGTH}개 중 ${asked.state.hitCount}개를 맞혔습니다.\n" +
                "고른 음을 먼저, 정답을 나중에 들려줍니다. 건반을 눌러 소리를 견줘 보세요."
        } else {
            asked.state.statusDescription
        }

        is AskedQuestion.Progression -> when {
            asked.state.phase == Phase.READY -> run.task.lesson.text.task
            asked.state.phase == Phase.GRADED && !asked.state.isCorrect ->
                "${PROGRESSION_LENGTH}개 중 ${asked.state.hitCount}개를 맞혔습니다.\n" +
                    "고른 화음을 먼저, 정답을 나중에 들려줍니다. 화음을 눌러 소리를 견줘 보세요."

            else -> asked.state.statusDescription
        }

        is AskedQuestion.Rhythm -> asked.state.statusDescription
        is AskedQuestion.Dictation -> asked.state.statusDescription
    }
    return when {
        asked.state.phase != Phase.READY -> description
        isMixing -> "이제 배운 소리를 모두 섞어 냅니다.\n$goalText"
        else -> "$description\n$goalText"
    }
}

/** 이 단계에서 얼마나 풀고, 무엇을 넘겨야 하는지. */
private val TrainingRunUiState.goalText: String
    get() {
        val goal = run.task.goal
        return when (run.task) {
            is TrainingTask.Lesson ->
                if (isIntroductory) "먼저 새 소리를 가장 비슷한 소리와 견줘 ${TrainingRun.SHORT_RUN_COUNT}문제를 풉니다." else goal.passText

            is TrainingTask.Review -> "${goal.window}문제 중 ${goal.required}개를 맞히면 복습을 마칩니다."
            is TrainingTask.Pair -> "${goal.window}문제 중 ${goal.required}개를 맞히면 오늘 맞힌 것으로 셉니다."
        }
    }

internal val AskedQuestion.steps: ListeningSteps?
    get() = when (this) {
        is AskedQuestion.Choice -> state.steps
        is AskedQuestion.Pitch -> state.steps
        is AskedQuestion.BassLine -> state.steps
        is AskedQuestion.Progression -> state.steps
        is AskedQuestion.Rhythm, is AskedQuestion.Dictation -> null
    }
