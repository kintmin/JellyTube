package com.kintmin.domain

import com.kintmin.domain.karaoke_pitch.model.PitchNote
import com.kintmin.domain.karaoke_pitch.model.PitchTrack
import com.kintmin.domain.karaoke_pitch.usecase.SegmentPitchNotesUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class SegmentPitchNotesUseCaseTest {

    private val useCase = SegmentPitchNotesUseCase()

    private fun hz(midi: Double): Float = (440.0 * 2.0.pow((midi - 69) / 12)).toFloat()

    /** 10ms 프레임. [segments] 는 (프레임 수, midi) 이고 midi 가 null 이면 무성이다. */
    private fun track(vararg segments: Pair<Int, Double?>): PitchTrack {
        val f0 = segments.flatMap { (frames, midi) -> List(frames) { midi?.let(::hz) ?: 0f } }
        return PitchTrack(f0.toFloatArray(), hopMs = 10)
    }

    @Test
    fun `같은 음이 이어지면 음표 하나가 된다`() {
        val notes = useCase(track(50 to 60.0))

        assertEquals(listOf(PitchNote(0, 500, 60)), notes)
    }

    @Test
    fun `반음 경계에서 흔들려도 한 음으로 남는다`() {
        val vibrato = (0 until 60).map { 1 to if (it % 4 < 2) 60.4 else 59.6 }.toTypedArray()

        val notes = useCase(track(*vibrato))

        assertEquals(1, notes.size)
        assertEquals(60, notes.single().midi)
    }

    @Test
    fun `충분히 오래 벗어나면 다음 음으로 넘어간다`() {
        val notes = useCase(track(30 to 60.0, 30 to 62.0))

        assertEquals(listOf(60, 62), notes.map { it.midi })
        assertEquals(300L, notes[1].startMs)
    }

    @Test
    fun `짧은 무성 틈은 같은 음이면 잇는다`() {
        val notes = useCase(track(20 to 64.0, 3 to null, 20 to 64.0))

        assertEquals(listOf(PitchNote(0, 430, 64)), notes)
    }

    @Test
    fun `긴 무성 틈은 음표를 나눈다`() {
        val notes = useCase(track(20 to 64.0, 20 to null, 20 to 64.0))

        assertEquals(2, notes.size)
    }

    @Test
    fun `너무 짧은 음은 버린다`() {
        val notes = useCase(track(11 to 60.0, 20 to null, 20 to 67.0))

        assertEquals(listOf(67), notes.map { it.midi })
    }

    @Test
    fun `목소리 범위 밖은 버린다`() {
        assertTrue(useCase(track(50 to 30.0, 50 to 90.0)).isEmpty())
    }
}
