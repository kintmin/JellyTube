package com.kintmin.presentation.ui.ear_training.progression_test

import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.rule.PROGRESSION_LENGTH
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.ListeningSteps
import com.kintmin.presentation.ui.ear_training.common.TONIC_CHORDS_LABEL
import com.kintmin.presentation.ui.ear_training.common.questionStep
import com.kintmin.presentation.ui.ear_training.common.tonicName
import com.kintmin.presentation.ui.ear_training.common.tonicTitleIn

internal val ProgressionTestUiState.steps: ListeningSteps
    get() = ListeningSteps(
        labels = listOf(TONIC_CHORDS_LABEL, question.tonality.tonicName, "문제"),
        current = when (questionStep) {
            EarTestStep.TonicChords -> 0
            EarTestStep.Tonic -> 1
            is EarTestStep.Chord -> 2
            else -> null
        },
    )

internal val ProgressionTestUiState.statusTitle: String
    get() = when (phase) {
        Phase.READY -> "화음의 자리를 들어 보세요"
        Phase.ANSWERING -> tonicTitleIn(question.tonality) ?: "어떤 화음으로 이어졌나요?"
        Phase.GRADED -> if (isCorrect) "정답입니다" else "틀렸습니다"
    }

/** [task] 는 무엇을 듣고 어떻게 답하는지다. */
internal fun ProgressionTestUiState.statusDescriptionOf(task: String): String = when (phase) {
    Phase.READY -> task
    Phase.ANSWERING -> "들린 차례대로 화음을 누르세요. 채운 칸을 누르면 비워집니다.\n화음 소리는 답을 확인한 뒤에 납니다."
    Phase.GRADED -> if (isCorrect) {
        "풀이는 가장 낮은 음만 먼저, 그다음 화음과 함께 들려줍니다. 화음을 눌러 소리를 견줘 보세요."
    } else {
        "${PROGRESSION_LENGTH}개 중 ${hitCount}개를 맞혔습니다.\n" +
            "고른 화음을 먼저, 정답을 나중에 들려줍니다. 화음을 눌러 소리를 견줘 보세요."
    }
}
