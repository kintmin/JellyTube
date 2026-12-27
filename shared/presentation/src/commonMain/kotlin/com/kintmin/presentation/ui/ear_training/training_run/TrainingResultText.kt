package com.kintmin.presentation.ui.ear_training.training_run

import com.kintmin.domain.ear_training.model.Training
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.domain.ear_training.rule.DAYS_TO_SOLVE_PAIR
import com.kintmin.domain.ear_training.rule.LESSON_REVIEW_COUNT
import com.kintmin.domain.ear_training.rule.goal
import com.kintmin.presentation.ui.ear_training.training.dayTextOf
import com.kintmin.presentation.ui.ear_training.training.pairTitleOf
import com.kintmin.presentation.ui.ear_training.training.passText

private const val TITLE_NOT_PASSED = "조금 더 연습해 봅시다"
private const val MAX_SHOWN_PAIRS = 3

internal data class TrainingResultText(val title: String, val description: String)

/** 이번에 푼 것까지 셈한 [training] 으로 적는, 기준을 넘었는지와 그래서 어떻게 되는지. */
internal fun TrainingRunUiState.resultTextIn(training: Training): TrainingResultText {
    val goal = run.task.goal
    return when (val task = run.task) {
        is TrainingTask.Lesson -> if (run.isPassed) {
            val days = training.progresses[task.lesson]?.daysUntilReview
            TrainingResultText(
                title = "통과했습니다",
                description = days?.let { "${dayTextOf(it)} 복습에 나옵니다. 사이를 벌려 가며 ${LESSON_REVIEW_COUNT}번 복습하면 익힌 과가 됩니다." }
                    ?: "복습까지 모두 마쳐 이미 익힌 과입니다.",
            )
        } else {
            TrainingResultText(TITLE_NOT_PASSED, "${goal.limit}문제를 모두 풀었지만 기준에 닿지 못했습니다. ${goal.passText} 내일 다시 해 보세요.")
        }

        is TrainingTask.Review -> if (run.isPassed) {
            training.progresses[task.lesson]?.daysUntilReview
                ?.let { TrainingResultText("복습을 마쳤습니다", "다음 복습은 ${dayTextOf(it)}입니다.") }
                ?: TrainingResultText("익힌 과가 됐습니다", "${LESSON_REVIEW_COUNT}번의 복습을 모두 마쳤습니다.")
        } else {
            TrainingResultText(TITLE_NOT_PASSED, "${goal.window}문제 중 ${goal.required}개를 맞히면 복습을 마칩니다. 내일 다시 나옵니다.")
        }

        is TrainingTask.Pair -> if (run.isPassed) {
            training.confusedPairs.find { it.lesson == task.lesson && it.choices == task.choices }
                ?.let {
                    TrainingResultText(
                        title = "오늘 맞힌 것으로 셌습니다",
                        description = "서로 다른 날 ${DAYS_TO_SOLVE_PAIR}번 맞히면 오답노트에서 빠집니다. 지금까지 ${it.solvedDayCount}번 맞혔습니다.",
                    )
                }
                ?: TrainingResultText("오답노트에서 뺐습니다", "서로 다른 날 ${DAYS_TO_SOLVE_PAIR}번 맞혔습니다. 다시 헷갈리면 돌아옵니다.")
        } else {
            TrainingResultText(TITLE_NOT_PASSED, "${goal.window}문제 중 ${goal.required}개를 맞히면 오늘 맞힌 것으로 셉니다. 내일 다시 해 보세요.")
        }
    }
}

/** 이번에 헷갈려 오답노트에 든 짝. 짝을 연습하다 틀린 것은 오답노트에서 세지 않는다. */
internal fun TrainingRunUiState.confusedTitlesIn(training: Training): List<String> = training.confusedPairs
    .filter { it.lastMissedAtMillis >= startedAtMillis }
    .take(MAX_SHOWN_PAIRS)
    .map { it.lesson.pairTitleOf(it.choices) }
