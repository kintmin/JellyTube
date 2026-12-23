package com.kintmin.presentation.ui.melody_edit.view

import com.kintmin.domain.melody_studio.model.MelodyNote
import org.junit.Assert.assertEquals
import org.junit.Test

class MelodyNoteTouchTest {

    private val grid = 240
    private val kick = 36

    private fun List<MelodyNote>.touchedAt(tick: Int) = indexTouchedAt(tick = tick, midi = kick, gridTick = grid, slopTick = grid)

    @Test
    fun `음표 사이의 빈칸을 누르면 이웃 음표가 잡히지 않는다`() {
        val notes = listOf(MelodyNote(0, grid, kick), MelodyNote(grid * 2, grid, kick))

        assertEquals(listOf(0, null, null, 1), listOf(grid - 1, grid, grid * 2 - 1, grid * 2).map { notes.touchedAt(it) })
    }

    @Test
    fun `간격보다 짧은 음표는 그 칸 안에서 넓게 잡힌다`() {
        val notes = listOf(MelodyNote(grid, grid / 4, kick))

        assertEquals(listOf(null, 0, null), listOf(grid - 1, grid * 2 - 1, grid * 2).map { notes.touchedAt(it) })
    }
}
