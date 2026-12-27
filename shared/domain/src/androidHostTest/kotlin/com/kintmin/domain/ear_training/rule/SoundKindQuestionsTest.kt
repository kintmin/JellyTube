package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarInterval
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.SoundKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundKindQuestionsTest {

    @Test
    fun `과에서 나오는 소리는 모두 그 종류의 소리에 들어 있다`() {
        // 빠진 소리가 있으면 그 답이 통계에서 말없이 사라진다.
        EarLesson.entries.forEach { lesson ->
            val kind = lesson.questions.soundKind ?: return@forEach
            assertTrue("$lesson", kind.questions.choiceNames!!.containsAll(lesson.questions.choiceNames!!))
        }
        SoundKind.entries.forEach { assertEquals(it, it.questions.soundKind) }
    }

    @Test
    fun `고른 소리와 들려주는 방식만 묻고 이름으로 저장했다 되돌려도 같다`() {
        CUSTOM_PRACTICE_KINDS.forEach { kind ->
            val names = kind.questions.choiceNames!!.filterIndexed { index, _ -> index % 2 == 0 }

            val asked = kind.questionsAsking(names.reversed(), EarTestLevel.ADVANCED)!!

            assertEquals("$kind", names, asked.choiceNames)
            assertEquals("$kind", asked, asked.soundKind!!.questionsAsking(asked.choiceNames!!, EarTestLevel.ADVANCED))
        }
        assertEquals(
            LessonQuestions.Intervals(EarTestLevel.ADVANCED, listOf(EarInterval.PERFECT_FOURTH, EarInterval.PERFECT_FIFTH)),
            SoundKind.INTERVAL.questionsAsking(listOf("PERFECT_FOURTH", "PERFECT_FIFTH"), EarTestLevel.ADVANCED),
        )
    }

    @Test
    fun `모르는 소리가 하나라도 있으면 되돌리지 않는다`() {
        assertNull(SoundKind.INTERVAL.questionsAsking(listOf("MAJOR_THIRD", "PERFECT_FIFTH", "나중에 생긴 음정"), EarTestLevel.BEGINNER))
        assertNull(SoundKind.INTERVAL.questionsAsking(listOf("MAJOR_THIRD", "PERFECT_FIFTH"), level = null))
    }
}
