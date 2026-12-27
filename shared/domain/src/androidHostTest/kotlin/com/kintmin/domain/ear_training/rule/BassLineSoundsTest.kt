package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.BassLineQuestion
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import org.junit.Assert.assertEquals
import org.junit.Test

class BassLineSoundsTest {

    private val question = BassLineQuestion(
        tonality = Tonality.MAJOR,
        tonicMidi = 60,
        chords = listOf(listOf(48, 64, 67, 72), listOf(55, 62, 67, 71), listOf(57, 64, 69, 72), listOf(53, 65, 69, 72)),
    )

    private val MelodyScore.notes get() = layers.filterIsInstance<MelodyNoteLayer>().flatMap { it.notes }

    /** 함께 울리는 음끼리 묶어 울리는 차례로 담는다. */
    private val MelodyScore.chords get() = notes.groupBy { it.startTick }.toSortedMap().values.map { chord -> chord.map { it.midi } }

    @Test
    fun `도를 들려준 뒤 화음을 차례로 들려준다`() {
        val sound = question.soundOf(EarTestPart.WHOLE)
        val leadIn = sound.score.notes.filter { sound.score.msOf(it.startTick) < sound.leadInMs }

        assertEquals(question.tonicMidi, leadIn.last().midi)
        assertEquals(question.chords, sound.score.chords.takeLast(question.chords.size))
    }

    @Test
    fun `문제만 들으면 도를 다시 알려 주지 않는다`() {
        assertEquals(question.chords, question.soundOf(EarTestPart.QUESTION).score.chords)
    }

    @Test
    fun `풀이는 가장 낮은 음만 이어 들려준 뒤 화음 속에서 다시 들려준다`() {
        assertEquals(
            question.bass.map { listOf(it) } + question.chords,
            question.soundOf(EarTestPart.SOLUTION).score.chords,
        )
    }

    @Test
    fun `견줘 듣는 소리는 고른 음을 건반이 내는 높이로 먼저 들려준 뒤 풀이를 잇는다`() {
        val chosen = listOf(0, 5, 9, 7)

        assertEquals(
            chosen.map { key -> question.soundOfKey(key).notes.map { it.midi } } + question.soundOf(EarTestPart.SOLUTION).score.chords,
            question.soundOfComparison(chosen).score.chords,
        )
    }

    @Test
    fun `정답인 건반은 문제에서 울린 높이로 들린다`() {
        val descending = BassLineQuestion(
            tonality = Tonality.MAJOR,
            tonicMidi = 60,
            chords = listOf(listOf(60, 67, 72, 76), listOf(59, 67, 71, 74), listOf(57, 69, 72, 76), listOf(53, 69, 72, 77)),
        )

        listOf(question, descending).forEach { question ->
            assertEquals(question.bass, question.answer.map { question.soundOfKey(it).notes.single().midi })
        }
    }

    @Test
    fun `도와 시 가운데 하나만 정답이면 다른 하나는 그 바로 옆 높이로 들린다`() {
        fun midiOf(question: BassLineQuestion, key: Int) = question.soundOfKey(key).notes.single().midi
        val withTi = BassLineQuestion(
            tonality = Tonality.MAJOR,
            tonicMidi = 60,
            chords = listOf(listOf(50, 65, 69, 74), listOf(55, 67, 71, 74), listOf(57, 69, 72, 76), listOf(59, 67, 71, 74)),
        )

        assertEquals(midiOf(question, 0) - 1, midiOf(question, 11))
        assertEquals(midiOf(withTi, 11) + 1, midiOf(withTi, 0))
    }
}
