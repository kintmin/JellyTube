package com.kintmin.presentation.ui.ear_training.common

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Phase
import com.kintmin.presentation.ui.ear_training.common.EarTestUiState.Sounding
import org.junit.Assert.assertEquals
import org.junit.Test

class SoundingCellsTest {

    private class State(override val phase: Phase, cell: Int) : EarTestUiState {
        override val sounding = Sounding(EarTestPart.WHOLE, isLeadIn = false, cell = cell)
        override val isCorrect = false
        override val canProceed = false
        override val leadInTonality: Tonality? = null
        override val parts = emptyList<EarTestPart>()
        override val gradedCount = 0
        override val correctCount = 0
    }

    private fun cellsIn(phase: Phase, level: EarTestLevel): List<IntRange?> =
        (0 until 16).map { State(phase, it).soundingCells(level, cellsPerBeat = 2, cellsPerBar = 8) }

    @Test
    fun `풀기 전에는 초급만 박마다 알리고 중급은 마디의 첫 박만 고급은 아무것도 알리지 않는다`() {
        assertEquals((0 until 16).map { it / 2 * 2..it / 2 * 2 + 1 }, cellsIn(Phase.ANSWERING, EarTestLevel.BEGINNER))
        assertEquals(listOf(0..1, 8..9), cellsIn(Phase.ANSWERING, EarTestLevel.INTERMEDIATE).filterNotNull().distinct())
        assertEquals(emptyList<IntRange>(), cellsIn(Phase.ANSWERING, EarTestLevel.ADVANCED).filterNotNull())
    }

    @Test
    fun `채점한 뒤에는 난이도와 상관없이 칸까지 알린다`() {
        EarTestLevel.entries.forEach { level ->
            assertEquals((0 until 16).map { it..it }, cellsIn(Phase.GRADED, level))
        }
    }
}
