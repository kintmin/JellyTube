package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.domain.ear_training.model.LessonProgress
import com.kintmin.domain.ear_training.rule.nextLessonOf

/** 과가 어디까지 왔는지 알리는 표시. 다음은 갈래마다 하나뿐이다. */
internal enum class LessonMark(val label: String) { PASSED("통과"), NEXT("다음"), LEFT("남음") }

/** [track] 의 과를 배우는 차례로 놓고 표시를 붙인 것. */
internal fun lessonMarksOf(track: EarLessonTrack, progresses: Map<EarLesson, LessonProgress>): Map<EarLesson, LessonMark> {
    val lessons = EarLesson.entries.filter { it.track == track }
    val next = nextLessonOf(lessons, progresses)
    return lessons.associateWith { lesson ->
        when (lesson) {
            in progresses -> LessonMark.PASSED
            next -> LessonMark.NEXT
            else -> LessonMark.LEFT
        }
    }
}

internal fun passedTextOf(marks: Collection<LessonMark>): String = "${marks.size}과 중 ${marks.count { it == LessonMark.PASSED }}과 통과"
