package com.kintmin.presentation.ui.ear_training.training

import com.kintmin.domain.ear_training.model.EarLesson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EarLessonTextTest {

    @Test
    fun `수준마다 부르는 이름이 다르고 숫자로 부르지 않는다`() {
        val stages = EarLesson.entries.map { it.stage }.distinct()

        val names = stages.map(::stageNameOf)

        assertEquals(stages.size, names.distinct().size)
        names.forEach { name -> assertFalse(name, name.any(Char::isDigit)) }
        assertEquals("본뜬 급수", stages.size, stages.map(::rcmRangeOf).distinct().size)
    }
}
