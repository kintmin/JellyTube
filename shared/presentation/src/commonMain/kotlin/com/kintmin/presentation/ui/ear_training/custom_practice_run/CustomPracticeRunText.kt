package com.kintmin.presentation.ui.ear_training.custom_practice_run

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.question.statusDescriptionOf
import com.kintmin.presentation.ui.ear_training.custom_practice_list.listenLimitLabelOf
import com.kintmin.presentation.ui.ear_training.tonicGuide
import com.kintmin.presentation.ui.ear_training.training.missTextOf
import com.kintmin.presentation.ui.ear_training.training.text

/** 결과에 적는 헷갈린 소리의 수. */
private const val MAX_SHOWN_MISSES = 3

/** [isSpoken] 이면 화면 낭독기가 읽을 글이다. */
internal fun CustomPracticeRunUiState.statusDescriptionOf(isSpoken: Boolean): String {
    val questions = practice.questions
    if (asked.state.phase != Phase.READY) return asked.statusDescriptionOf(questions.task, isSpoken)
    val limitText = practice.listenLimit?.let { " 한 문제를 ${listenLimitLabelOf(it)} 들을 수 있습니다." }.orEmpty()
    return listOfNotNull(
        questions.task,
        (questions as? LessonQuestions.Pitches)?.tonality?.tonicGuide,
        "${practice.questionCount}문제를 풉니다.$limitText",
    ).joinToString("\n")
}

/** 무엇을 듣고 어떻게 답하는지. 같은 소리를 같은 방식으로 묻는 과의 글을 쓴다. */
private val LessonQuestions.task: String
    get() = EarLesson.entries.first { it.questions.soundKind == soundKind && it.questions.level == level }.text.task

private val LessonQuestions.level: EarTestLevel? get() = (this as? LessonQuestions.Intervals)?.level

internal val CustomPracticeRunUiState.resultTitle: String
    get() = if (hitCount == answers.size) "${answers.size}문제를 모두 맞혔습니다" else "${answers.size}문제 중 ${hitCount}개를 맞혔습니다"

/** 무엇을 무엇으로 잘못 들었는지. 잦은 것부터 몇 개만 적는다. */
internal val CustomPracticeRunUiState.missTexts: List<String>
    get() = answers
        .filter { it.name != it.chosenName }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(MAX_SHOWN_MISSES)
        .map { (heard, count) -> practice.questions.missTextOf(heard.name, heard.chosenName, count) }
