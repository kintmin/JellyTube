package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EarTestLineTest {

    private val chord = listOf(48, 52, 55)
    private val layers = earTestSoundOf { playOverChord(chord, melodies = listOf(65, 64)) }.score.layers.map { (it as MelodyNoteLayer).notes }
    private val chordNotes = layers.first()
    private val melodyNotes = layers.last()

    @Test
    fun `화음 위에 얹는 음마다 그 앞에서 화음을 새로 친다`() {
        val strikes = chordNotes.groupBy { it.startTick }

        melodyNotes.forEachIndexed { index, note ->
            val previousTick = melodyNotes.getOrNull(index - 1)?.startTick ?: -1
            val strike = strikes.entries.single { it.key in previousTick + 1 until note.startTick }.value
            assertEquals(chord, strike.map { it.midi })
            assertTrue(strike.all { note.startTick < it.endTick })
        }
    }

    @Test
    fun `앞의 음은 화음을 새로 치는 동안에도 이어져 다음 음으로 바로 움직인다`() {
        melodyNotes.zipWithNext { note, next -> assertEquals(note.endTick, next.startTick) }
    }
}
