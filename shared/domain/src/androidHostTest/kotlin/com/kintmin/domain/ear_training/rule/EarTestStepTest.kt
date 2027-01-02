package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EarTestStepTest {

    private val random = Random(7)
    private val levels = EarTestLevel.entries

    private val EarTestSound.pitched: List<MelodyNote>
        get() = score.layers.filterIsInstance<MelodyNoteLayer>().filter { !it.instrument.isDrums }.flatMap { it.notes }

    /** [step] 이라고 알리는 동안 새로 울린 음. */
    private fun EarTestSound.midisDuring(step: EarTestStep): List<Int> =
        pitched.filter { stepAt(score.msOf(it.startTick) + 1) == step }.map { it.midi }

    @Test
    fun `으뜸음이라고 알리는 동안에는 으뜸음 하나만 울린다`() {
        Tonality.entries.forEach { tonality ->
            repeat(50) {
                val pitch = nextPitchQuestion(PitchTest.entries.first { it.isRelative }, tonality, previous = null, random)
                val cadence = nextCadenceQuestion(levels.random(random), tonality, previous = null, random)
                val bassLine = nextBassLineQuestion(tonality, previous = null, random)
                val dictation = nextMelodyDictationQuestion(levels.random(random), tonality, previous = null, random)

                assertEquals(listOf(pitch.tonicMidi), pitch.soundOf(EarTestPart.WHOLE).midisDuring(EarTestStep.Tonic))
                assertEquals(listOf(cadence.tonicMidi), cadence.soundOf(EarTestPart.WHOLE, chosen = null).midisDuring(EarTestStep.Tonic))
                assertEquals(listOf(bassLine.tonicMidi), bassLine.soundOf(EarTestPart.WHOLE).midisDuring(EarTestStep.Tonic))
                assertEquals(listOf(dictation.tonicMidi), dictation.soundFromTonic.midisDuring(EarTestStep.Tonic))
            }
        }
    }

    @Test
    fun `화음은 울리는 차례대로 알린다`() {
        repeat(50) {
            val bassLine = nextBassLineQuestion(Tonality.MAJOR, previous = null, random)
            listOf(EarTestPart.WHOLE, EarTestPart.QUESTION).forEach { part ->
                val sound = bassLine.soundOf(part)
                bassLine.chords.forEachIndexed { index, chord -> assertEquals(chord, sound.midisDuring(EarTestStep.Chord(index))) }
            }
            val solution = bassLine.soundOf(EarTestPart.SOLUTION)
            bassLine.chords.forEachIndexed { index, chord ->
                assertEquals("풀이는 베이스를 먼저 들려준다", chord.take(1) + chord, solution.midisDuring(EarTestStep.Chord(index)))
            }
        }
    }

    @Test
    fun `맞힐 멜로디 음은 화음이 아니라 그 음이 울릴 때 알린다`() {
        repeat(50) {
            val question = nextMelodyChordQuestion(levels.random(random), previous = null, random)
            val sound = question.soundOf(EarTestPart.QUESTION)

            question.chords.indices.forEach { index ->
                assertEquals(1, sound.midisDuring(EarTestStep.NoteOverChord(index)).size)
                assertTrue(sound.midisDuring(EarTestStep.Chord(index)).size > 1)
            }
        }
    }

    @Test
    fun `두 멜로디 사이의 쉼에서는 아무것도 울린다고 알리지 않는다`() {
        val question = nextMelodyVariationQuestion(listOf(setOf(MelodyVariation.MOVED)), previous = null, random)
        val sound = question.soundOf(EarTestPart.WHOLE)
        val firstEnd = sound.pitched.take(question.motif.steps.size).maxOf { it.endTick }

        assertEquals(EarTestStep.Melody(0), sound.stepAt(0))
        assertNull(sound.stepAt(sound.score.msOf(firstEnd) + 1))
        assertEquals(EarTestStep.Melody(1), sound.stepAt(sound.score.endMs - 1))
        assertNull(sound.stepAt(sound.score.endMs))
    }

    @Test
    fun `울리는 칸은 정답의 칸과 맞고 예비 박에는 없다`() {
        levels.forEach { level ->
            repeat(50) {
                val rhythm = nextRhythmQuestion(RhythmTest.MELODY, level, previous = null, random)
                val dictation = nextMelodyDictationQuestion(level, Tonality.MINOR, previous = null, random)

                assertEquals(rhythm.answer.map { it.cell }.toSet(), rhythm.sound.answerCells)
                assertEquals(rhythm.answer.map { it.cell }.toSet(), rhythm.soundWithoutCountIn.answerCells)
                assertEquals(rhythm.answer.map { it.cell }.toSet(), rhythm.soundOfComparison(rhythm.answer).answerCells)
                assertEquals(dictation.answer.keys, dictation.soundFromTonic.answerCells)
                assertEquals(dictation.answer.keys, dictation.soundOfComparison(dictation.answer).answerCells)
                assertNull(rhythm.sound.cellAt(0))
                assertNull(dictation.soundFromTonic.cellAt(0))
            }
        }
    }

    private val EarTestSound.answerCells: Set<Int>
        get() = pitched.mapNotNull { cellAt(score.msOf(it.startTick) + 1) }.toSet()
}
