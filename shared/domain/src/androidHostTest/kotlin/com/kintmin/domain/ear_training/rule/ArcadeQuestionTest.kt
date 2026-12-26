package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ArcadeQuestion
import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArcadeQuestionTest {

    private val stages = arcadeStagesOf(game = null)

    private fun questionsOf(stage: ArcadeStage): List<ArcadeQuestion> {
        val random = Random(1)
        return generateSequence(nextArcadeQuestion(stage, previous = null, random)) { nextArcadeQuestion(stage, it, random) }
            .take(200)
            .toList()
    }

    private val EarTestSound.notes get() = score.layers.filterIsInstance<MelodyNoteLayer>().flatMap { it.notes }
    private val EarTestSound.midis get() = notes.map { it.midi }.toSet()

    @Test
    fun `정답은 늘 놓인 보기에 있고 모든 보기가 정답으로 나온다`() {
        stages.forEach { stage ->
            val questions = questionsOf(stage)

            assertEquals("$stage", questions.first().choiceNames.indices.toSet(), questions.map { it.answerIndex }.toSet())
        }
    }

    @Test
    fun `틀린 뒤 견줘 들려주는 정답은 문제에서 들은 음이고 다른 보기와는 소리가 다르다`() {
        stages.flatMap { questionsOf(it).take(20) }.forEach { question ->
            val answer = question.soundOfChoice(question.answerIndex)

            assertTrue("$question", question.soundOfQuestion(fromTonic = false).midis.containsAll(answer.midis))
            (question.choiceNames.indices - question.answerIndex).forEach { assertNotEquals(answer, question.soundOfChoice(it)) }
        }
    }

    @Test
    fun `으뜸음을 이어 쓰는 스테이지는 높이가 그대로이고 음은 앞 문제와 다르다`() {
        val kept = stages.filter { it.keepsTonic }
        assertTrue(kept.isNotEmpty())

        kept.map { stage -> questionsOf(stage).map { (it as ArcadeQuestion.Pitches).question } }.forEach { questions ->
            questions.zipWithNext { previous, next ->
                assertEquals(previous.tonicMidi, next.tonicMidi)
                assertNotEquals(previous.answer, next.answer)
            }
        }
    }

    @Test
    fun `세 화음의 끝맺음은 으뜸화음에서 시작하고 가장 높은 끝음이 보기마다 같다`() {
        val asked = (stages.map { it.questions } + EarLesson.entries.map { it.questions })
            .filterIsInstance<LessonQuestions.ThreeChordCadences>()
        val random = Random(1)

        asked.map { it.choices }.forEach { choices ->
            repeat(200) {
                val phrases = nextThreeChordCadenceQuestion(choices, previous = null, random).phrases

                assertEquals(choices.toSet(), phrases.keys)
                assertEquals(setOf(ProgressionChord.ONE), phrases.values.map { it.chords.first() }.toSet())
                assertEquals("$choices", 1, phrases.values.map { it.voicings.last().last() }.toSet().size)
            }
        }
    }

    @Test
    fun `세 화음의 끝맺음은 종류마다 베이스가 정해진 자리로 끝난다`() {
        fun endOf(cadence: Cadence): List<Int> {
            val question = nextThreeChordCadenceQuestion(listOf(cadence), previous = null, Random(1))
            return question.phrases.getValue(cadence).endingVoicings.map { (it.first() - question.tonicMidi).mod(SEMITONES_PER_OCTAVE) }
        }

        assertEquals(listOf(7, 0), endOf(Cadence.AUTHENTIC))
        assertEquals(listOf(5, 7), endOf(Cadence.HALF))
        assertEquals(listOf(7, 9), endOf(Cadence.DECEPTIVE))
        assertEquals(listOf(5, 0), endOf(Cadence.PLAGAL))
    }

    @Test
    fun `음계와 으뜸음까지의 길은 울리는 음의 건반을 그때마다 알린다`() {
        val random = Random(1)
        Tonality.entries.forEach { tonality ->
            repeat(50) {
                val question = nextPitchQuestion(PitchTest.RELATIVE_NOTE, tonality, previous = null, random)

                fun EarTestSound.keys() = notes.map { note ->
                    val key = (stepAt(score.msOf(note.startTick) + 1) as EarTestStep.Key).key
                    assertEquals((note.midi - question.doMidi).mod(SEMITONES_PER_OCTAVE), key)
                    key
                }
                val scale = question.soundOfScale().keys()
                val toTonic = question.soundToTonic().keys()

                assertEquals(tonality.keys, scale.toSet())
                assertEquals(listOf(tonality.tonicKey, tonality.tonicKey), listOf(scale.first(), scale.last()))
                assertEquals(listOf(question.answer.single(), tonality.tonicKey), listOf(toTonic.first(), toTonic.last()))
            }
        }
    }
}
