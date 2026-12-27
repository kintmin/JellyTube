package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.TrainingGoal
import com.kintmin.domain.ear_training.model.TrainingTask

/**
 * 트레이닝 한 번. [results] 는 답한 차례대로 맞혔는지다. 새 소리가 있는 과는 [introductoryPairs] 로 둘 중에 고른 다음 모두 섞어
 * 고르고, 통과는 섞은 것만으로 정한다.
 */
data class TrainingRun(val task: TrainingTask, val results: List<Boolean> = emptyList()) {

    private val introductoryPairs = (task as? TrainingTask.Lesson)?.lesson?.introductoryPairs.orEmpty()
    private val introductoryCount = if (introductoryPairs.isEmpty()) 0 else SHORT_RUN_COUNT

    val goal: TrainingGoal = task.goal

    /** 기준을 넘었는지 따지는 답. */
    val scoredResults: List<Boolean> = results.drop(introductoryCount)

    /** 다음 문제가 새 소리를 둘 중에 고르는 것인지. */
    val isIntroductory: Boolean = results.size < introductoryCount

    /** 다음 문제부터 고르는 보기가 달라지는지. */
    val startsStep: Boolean = results.isEmpty() || results.size == introductoryCount

    val nextQuestions: LessonQuestions
        get() = when {
            task is TrainingTask.Pair -> task.lesson.questions.narrowedTo(task.choices)
            isIntroductory -> task.lesson.questions.narrowedTo(introductoryPairs[results.size % introductoryPairs.size])
            else -> task.lesson.questions
        }

    val isPassed: Boolean = scoredResults.takeLast(goal.window).count { it } >= goal.required

    /** 과는 기준을 넘으면 바로 끝나고, 복습과 헷갈린 짝은 넘었어도 정한 만큼 푼다. */
    val isOver: Boolean = scoredResults.size >= goal.limit || task is TrainingTask.Lesson && isPassed

    fun answered(isCorrect: Boolean): TrainingRun = copy(results = results + isCorrect)

    companion object {
        /** 둘 중에 고르기, 복습, 헷갈린 짝에서 푸는 문제의 수. */
        const val SHORT_RUN_COUNT = 6
    }
}

private val SHORT_RUN_GOAL = TrainingGoal(required = 5, window = TrainingRun.SHORT_RUN_COUNT, limit = TrainingRun.SHORT_RUN_COUNT)
private val LESSON_GOAL = TrainingGoal(required = 8, window = 10, limit = 20)

/** 둘 중 하나는 찍어도 반은 맞는다. */
private val TWO_CHOICES_GOAL = LESSON_GOAL.copy(required = 9)

/** 칸을 채우는 문제는 하나에 오래 걸리고, 찍어서는 맞힐 수 없다. */
private val FILLING_GOAL = TrainingGoal(required = 4, window = 5, limit = 10)

val TrainingTask.goal: TrainingGoal
    get() = when {
        this !is TrainingTask.Lesson -> SHORT_RUN_GOAL
        lesson.questions.isFilling -> FILLING_GOAL
        lesson.questions.choiceNames?.size == 2 -> TWO_CHOICES_GOAL
        else -> LESSON_GOAL
    }

private val LessonQuestions.isFilling: Boolean get() = choiceNames == null && this !is LessonQuestions.Pitches
