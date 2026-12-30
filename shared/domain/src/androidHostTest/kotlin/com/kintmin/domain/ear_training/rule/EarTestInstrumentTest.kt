package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestLevel
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.RhythmLine
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class EarTestInstrumentTest {

    @Test
    fun `어느 문제든 드럼이 아닌 소리는 모두 같은 악기로 낸다`() {
        val random = Random(1)
        val level = EarTestLevel.ADVANCED
        val choices = EarLesson.entries.filter { it.questions.game != null && it != EarLesson.DEGREE_CHORD }
            .filter { it.questions !is LessonQuestions.Rhythms }
            .map { nextChoiceQuestion(it.questions, previous = null, random = random).soundOfQuestion() }
        val progressions = EarLesson.entries.map { it.questions }.filterIsInstance<LessonQuestions.Progressions>().last()
        val others = listOf(
            nextPitchQuestion(PitchTest.RELATIVE_CHORD, Tonality.MINOR, previous = null, random).soundOf(EarTestPart.WHOLE),
            nextProgressionQuestion(progressions.tonality, progressions.known, progressions.added, previous = null, random).soundOf(EarTestPart.WHOLE),
            nextBassLineQuestion(Tonality.MAJOR, previous = null, random).soundOf(EarTestPart.WHOLE),
            nextMelodyDictationQuestion(level, Tonality.MAJOR, previous = null, random).soundFromTonic,
        ) + RhythmTest.entries.map { nextRhythmQuestion(it, level, previous = null, random).sound }

        val instruments = (choices + others).flatMap { it.score.layers }.map { (it as MelodyNoteLayer).instrument }.filterNot { it.isDrums }
        assertEquals(setOf(EAR_TEST_INSTRUMENT), instruments.toSet())
    }

    @Test
    fun `킥과 스네어는 어느 문제에서나 어쿠스틱 드럼으로 낸다`() {
        val random = Random(1)
        val meter = nextMeterQuestion(EarTestLevel.BEGINNER, previous = null, random).soundOf(EarTestPart.WHOLE, chosen = null)
        val rhythm = nextRhythmQuestion(RhythmTest.DRUMS, EarTestLevel.ADVANCED, previous = null, random).sound
        val drumMidis = RhythmLine.entries.mapNotNull { it.drumMidi }.toSet()

        listOf(meter, rhythm).forEach { sound ->
            val drums = sound.score.layers.map { it as MelodyNoteLayer }.filter { it.instrument.isDrums }
            val played = drums.flatMap { layer -> layer.notes.filter { it.midi in drumMidis }.map { layer.instrument to it.midi } }

            assertEquals(drumMidis.map { MelodyInstrument.ACOUSTIC_DRUMS to it }.toSet(), played.toSet())
        }
    }
}
