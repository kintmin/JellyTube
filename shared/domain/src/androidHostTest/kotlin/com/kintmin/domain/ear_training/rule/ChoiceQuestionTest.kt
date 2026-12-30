package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.ChoiceQuestion
import com.kintmin.domain.ear_training.model.ArcadeStage
import com.kintmin.domain.ear_training.model.Cadence
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestSound
import com.kintmin.domain.ear_training.model.EarTestStep
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.domain.ear_training.model.ProgressionChord
import com.kintmin.domain.ear_training.model.Tonality
import com.kintmin.domain.melody_studio.model.MelodyInstrument
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChoiceQuestionTest {

    private val lessons = EarLesson.entries.filter { it.questions.game != null && it != EarLesson.DEGREE_CHORD }
    private val stages = (arcadeStagesOf(game = null) + lessons.map { ArcadeStage(it, it.questions) })
        .filter { it.questions !is LessonQuestions.Rhythms }

    private fun questionsOf(stage: ArcadeStage): List<ChoiceQuestion> {
        val random = Random(1)
        fun nextTo(previous: ChoiceQuestion?) = nextChoiceQuestion(stage.questions, previous, stage.keepsTonic, random)
        return generateSequence(nextTo(null), ::nextTo).take(200).toList()
    }

    private val EarTestSound.notes get() = score.layers.filterIsInstance<MelodyNoteLayer>().flatMap { it.notes }

    /** 드럼을 뺀 음. 박자는 드럼 없이 낸 문제도 풀이에서는 드럼을 더해 들려준다. */
    private val EarTestSound.midis
        get() = score.layers.filterIsInstance<MelodyNoteLayer>()
            .filter { it.instrument != MelodyInstrument.DRUMS }
            .flatMap { layer -> layer.notes.map { it.midi } }
            .toSet()

    @Test
    fun `정답은 늘 놓인 보기에 있고 모든 보기가 정답으로 나온다`() {
        stages.forEach { stage ->
            val questions = questionsOf(stage)

            assertEquals("$stage", questions.first().choiceNames.indices.toSet(), questions.map { it.answerIndex }.toSet())
        }
    }

    @Test
    fun `답한 기록에 남는 보기의 이름은 그 과의 보기 이름이다`() {
        stages.forEach { stage ->
            assertEquals("$stage", stage.questions.choiceNames, questionsOf(stage).first().choiceNames)
        }
    }

    @Test
    fun `틀린 뒤 견줘 들려주는 정답은 문제에서 들은 음이고 다른 보기와는 소리가 다르다`() {
        stages.flatMap { questionsOf(it).take(20) }.forEach { question ->
            val answer = question.soundOfChoice(question.answerIndex)

            assertTrue("$question", question.soundOfQuestion().midis.containsAll(answer.midis))
            (question.choiceNames.indices - question.answerIndex).forEach { assertNotEquals(answer, question.soundOfChoice(it)) }
        }
    }

    @Test
    fun `견줘 듣는 소리는 고른 보기 다음에 정답이 울리고 어느 보기가 울리는지 알린다`() {
        // 박자는 보기가 아니라 함께 셀 박을 알린다.
        stages.flatMap { questionsOf(it).take(20) }.filterNot { it is ChoiceQuestion.Meters }.forEach { question ->
            val chosen = question.choiceNames.indices.first { it != question.answerIndex }
            val sound = question.soundOfComparison(chosen)

            fun midisDuring(index: Int) = sound.notes
                .filter { sound.stepAt(sound.score.msOf(it.startTick) + 1) == EarTestStep.Choice(index) }
                .map { it.midi }
            assertEquals(question.soundOfChoice(chosen).notes.map { it.midi }, midisDuring(chosen))
            assertEquals(question.soundOfChoice(question.answerIndex).notes.map { it.midi }, midisDuring(question.answerIndex))
            assertEquals(EarTestStep.Choice(chosen), sound.stepAt(0))
        }
    }

    @Test
    fun `으뜸음을 이어 쓰는 스테이지는 높이가 그대로이고 음은 앞 문제와 다르다`() {
        val kept = stages.filter { it.keepsTonic }
        assertTrue(kept.isNotEmpty())

        kept.map { stage -> questionsOf(stage).map { (it as ChoiceQuestion.Pitches).question } }.forEach { questions ->
            questions.zipWithNext { previous, next ->
                assertEquals(previous.tonicMidi, next.tonicMidi)
                assertNotEquals(previous.answer, next.answer)
            }
        }
    }

    @Test
    fun `세 화음의 끝맺음은 으뜸화음에서 시작하고 가장 높은 끝음이 보기마다 같다`() {
        val asked = stages.map { it.questions }.filterIsInstance<LessonQuestions.ThreeChordCadences>()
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
