package com.kintmin.domain

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet
import com.kintmin.domain.karaoke_pitch.model.PitchNoteSheet.Edge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchNoteSheetTest {

    private val sheet = PitchNoteSheet(
        durationMs = 10_000,
        notes = listOf(PitchNote(1_000, 1_500, 60), PitchNote(2_000, 2_500, 64)),
    )

    @Test
    fun `끝을 늘리면 다음 음표 시작에 붙는다`() {
        val result = sheet.resizeEdge(0, Edge.End, 3_000)

        assertEquals(PitchNote(1_000, 2_000, 60), result.notes[0])
    }

    @Test
    fun `시작을 앞으로 끌면 앞 음표 끝에 붙는다`() {
        val result = sheet.resizeEdge(1, Edge.Start, 0)

        assertEquals(PitchNote(1_500, 2_500, 64), result.notes[1])
    }

    @Test
    fun `첫 음표 시작은 0초 앞으로 가지 않고 마지막 음표 끝은 곡 끝을 넘지 않는다`() {
        assertEquals(0L, sheet.resizeEdge(0, Edge.Start, -500).notes[0].startMs)
        assertEquals(10_000L, sheet.resizeEdge(1, Edge.End, 20_000).notes[1].endMs)
    }

    @Test
    fun `줄여도 최소 길이보다 짧아지지 않는다`() {
        val result = sheet.resizeEdge(0, Edge.End, 1_000)

        assertEquals(1_000 + PitchNote.MIN_DURATION_MS, result.notes[0].endMs)
    }

    @Test
    fun `빈칸에 넣으면 기본 길이로 들어가고 다음 음표가 가까우면 그 앞에서 끊긴다`() {
        assertEquals(PitchNote(5_000, 5_000 + PitchNoteSheet.NEW_NOTE_MS, 62), sheet.insert(5_000, 62).notes[2])
        assertEquals(PitchNote(1_800, 2_000, 62), sheet.insert(1_800, 62).notes[1])
    }

    @Test
    fun `음표 안이나 최소 길이보다 좁은 자리에는 넣지 않는다`() {
        assertFalse(sheet.canInsert(1_200))
        assertFalse(sheet.canInsert(1_950))
        assertSame(sheet, sheet.insert(1_950, 62))
        assertTrue(sheet.canInsert(1_500))
    }

    @Test
    fun `버튼으로 넣는 음 높이는 앞 음을 따르고 앞이 없으면 뒤 음을 따른다`() {
        assertEquals(60, sheet.midiNear(1_800))
        assertEquals(60, sheet.midiNear(500))
        assertEquals(PitchNoteSheet.DEFAULT_MIDI, PitchNoteSheet(10_000, emptyList()).midiNear(500))
    }

    @Test
    fun `음높이는 목소리 범위 안으로 묶인다`() {
        assertEquals(PitchNote.HIGHEST_MIDI, sheet.setMidi(0, 120).notes[0].midi)
        assertEquals(PitchNote.LOWEST_MIDI, sheet.setMidi(0, 0).notes[0].midi)
    }

    @Test
    fun `전체를 밀면 모든 음표가 같이 움직인다`() {
        val result = sheet.shift(50)

        assertEquals(listOf(PitchNote(1_050, 1_550, 60), PitchNote(2_050, 2_550, 64)), result.notes)
    }

    @Test
    fun `전체 밀기는 0초와 곡 끝에서 멈춘다`() {
        assertEquals(0L, sheet.shift(-5_000).notes[0].startMs)
        assertEquals(10_000L, sheet.shift(20_000).notes[1].endMs)
    }

    @Test
    fun `고른 음표만 한꺼번에 지운다`() {
        assertEquals(listOf(PitchNote(2_000, 2_500, 64)), sheet.delete(setOf(0)).notes)
        assertEquals(emptyList<PitchNote>(), sheet.delete(setOf(0, 1)).notes)
    }

    @Test
    fun `사각형에 시간과 높이가 함께 걸린 음표만 고른다`() {
        assertEquals(setOf(0, 1), sheet.indicesIn(1_400, 2_100, 60, 64))
        assertEquals(setOf(1), sheet.indicesIn(2_100, 1_400, 64, 62))
        assertEquals(emptySet<Int>(), sheet.indicesIn(1_600, 1_900, 50, 80))
    }

    @Test
    fun `여러 음을 함께 옮기고, 하나라도 범위를 넘으면 옮기지 않는다`() {
        assertEquals(listOf(61, 65), sheet.transpose(setOf(0, 1), 1).notes.map { it.midi })
        val nearTop = sheet.setMidi(1, PitchNote.HIGHEST_MIDI)
        assertFalse(nearTop.canTranspose(setOf(0, 1), 1))
        assertSame(nearTop, nearTop.transpose(setOf(0, 1), 1))
    }
}
