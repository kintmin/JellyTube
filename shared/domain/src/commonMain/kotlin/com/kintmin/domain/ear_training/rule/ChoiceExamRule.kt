package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.AnsweredSession
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTrainingMode
import kotlin.math.roundToInt

/** 듣고 고르기 시험 하나의 문제 수. */
const val CHOICE_EXAM_QUESTION_COUNT = 30

/** 듣고 고르기 시험이 있는 단계. */
val CHOICE_EXAM_STAGES: List<Int> = EarLesson.entries.map { it.stage }.distinct()

/**
 * [stage] 의 듣고 고르기 시험이 문제마다 묻는 과. 그 단계에서 하나를 고르는 문제를 종류마다 고르게 나눠 이어서 내고, 종류마다
 * 보기가 가장 많은 과로 묻는다. 보기의 수가 같으면 먼저 배우는 과다.
 */
fun choiceExamLessonsOf(stage: Int): List<EarLesson> {
    val lessons = EarLesson.entries
        .filter { it.stage == stage && it.questions.choiceNames != null }
        .groupBy { it.questions::class }
        .map { (_, sameQuestions) -> sameQuestions.maxBy { it.questions.choiceNames.orEmpty().size } }
    // 나누어떨어지지 않으면 앞의 과에서 하나씩 더 낸다.
    return List(CHOICE_EXAM_QUESTION_COUNT) { lessons[it % lessons.size] }.sortedBy { it.ordinal }
}

/** 100점으로 친 점수. */
fun choiceExamScoreOf(correctCount: Int): Int = (correctCount * 100f / CHOICE_EXAM_QUESTION_COUNT).roundToInt()

/** 단계마다 가장 높은 점수. 끝까지 보지 않은 시험에는 점수가 없다. */
internal fun choiceExamBestsOf(sessions: List<AnsweredSession>): Map<Int, Int> = sessions
    .filter { it.mode == EarTrainingMode.CHOICE_EXAM && it.questionCount >= CHOICE_EXAM_QUESTION_COUNT }
    .mapNotNull { session -> session.lesson?.let { it.stage to choiceExamScoreOf(session.correctCount) } }
    .groupBy({ (stage, _) -> stage }, { (_, score) -> score })
    .mapValues { (_, scores) -> scores.max() }
