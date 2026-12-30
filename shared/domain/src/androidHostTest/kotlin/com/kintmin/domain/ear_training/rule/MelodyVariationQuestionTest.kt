package com.kintmin.domain.ear_training.rule

import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarTestPart
import com.kintmin.domain.ear_training.model.LessonQuestions
import com.kintmin.domain.ear_training.model.MelodyVariation
import com.kintmin.domain.ear_training.model.MelodyVariationQuestion
import com.kintmin.domain.melody_studio.model.MelodyNote
import com.kintmin.domain.melody_studio.model.MelodyNoteLayer
import com.kintmin.domain.melody_studio.model.MelodyScore
import com.kintmin.musictheory.Pitch.Companion.SEMITONES_PER_OCTAVE
import com.kintmin.musictheory.Scale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MelodyVariationQuestionTest {

    private val lessonChoices = EarLesson.entries.map { it.questions }.filterIsInstance<LessonQuestions.MelodyVariations>().map { it.choices }

    /** 과가 묻는 보기마다 그것으로 낸 문제. */
    private val questions: Map<List<MelodyVariation>, List<MelodyVariationQuestion>> = lessonChoices.associateWith { choices ->
        val random = Random(1)
        val answers = choices.map { setOf(it) }
        generateSequence(nextMelodyVariationQuestion(answers, previous = null, random)) { nextMelodyVariationQuestion(answers, it, random) }
            .take(1_000)
            .toList()
    }

    /** 울린 소리를 멜로디마다 나눈 것. 멜로디의 음의 수는 늘 같다. */
    private fun MelodyVariationQuestion.melodiesIn(score: MelodyScore): List<List<MelodyNote>> =
        score.layers.flatMap { (it as MelodyNoteLayer).notes }.chunked(motif.steps.size)

    /** 도에서 음계를 따라 센 칸 수. 음계 밖의 음이면 실패한다. */
    private fun MelodyVariationQuestion.stepsOf(melody: List<MelodyNote>): List<Int> = melody.map { note ->
        val scale = Scale.IONIAN.degrees.map { it.semitones }
        val distance = note.midi - doMidi
        val index = scale.indexOf(distance.mod(SEMITONES_PER_OCTAVE))
        assertTrue("음계 밖의 음 ${note.midi}", index >= 0)
        distance.floorDiv(SEMITONES_PER_OCTAVE) * scale.size + index
    }

    /** 울린 두 멜로디만 견줘 알아낸 바뀐 방식. */
    private fun MelodyVariationQuestion.variationsHeardIn(from: List<MelodyNote>, to: List<MelodyNote>): Set<MelodyVariation> {
        val (fromSteps, toSteps) = stepsOf(from) to stepsOf(to)
        val (fromLengths, toLengths) = from.map { it.lengthTick } to to.map { it.lengthTick }
        val shift = toSteps.first() - fromSteps.first()
        val heard = buildSet {
            when (toLengths) {
                fromLengths -> Unit
                fromLengths.map { it * 2 } -> add(MelodyVariation.STRETCHED)
                else -> {
                    assertEquals(fromLengths.sum(), toLengths.sum())
                    add(MelodyVariation.RHYTHM)
                }
            }
            if (toSteps == fromSteps.map { 2 * fromSteps.first() - it }) {
                add(MelodyVariation.INVERTED)
            } else {
                assertEquals(fromSteps.dropLast(1).map { it + shift }, toSteps.dropLast(1))
                if (shift != 0) add(MelodyVariation.MOVED)
                if (toSteps.last() != fromSteps.last() + shift) add(MelodyVariation.ENDING)
            }
        }
        return heard.ifEmpty { setOf(MelodyVariation.SAME) }
    }

    @Test
    fun `그 과의 답이 모두 나오고 도의 높이는 문제마다 바뀐다`() {
        questions.forEach { (choices, questions) ->
            assertEquals(choices.toSet(), questions.map { it.answer.single() }.toSet())
            questions.zipWithNext { previous, next -> assertNotEquals(previous.doMidi, next.doMidi) }
        }
    }

    @Test
    fun `답을 정해 주면 그 답만 모두 나온다`() {
        val answers = listOf(setOf(MelodyVariation.SAME), setOf(MelodyVariation.INVERTED))
        val random = Random(1)

        val questions = List(100) { nextMelodyVariationQuestion(answers, previous = null, random) }

        assertEquals(answers.toSet(), questions.map { it.answer }.toSet())
    }

    @Test
    fun `들린 두 멜로디를 견주면 답과 똑같은 것만 바뀌어 있다`() {
        questions.values.flatten().forEach { question ->
            val (from, to) = question.melodiesIn(question.soundOf(EarTestPart.WHOLE).score)

            assertEquals("$question", question.answer, question.variationsHeardIn(from, to))
        }
    }

    @Test
    fun `끝이 바뀌면 옮겼더라도 처음의 끝 음과 다르고 리듬은 끝이 아닌 곳부터 달라진다`() {
        questions.values.flatten().forEach { question ->
            val (from, to) = question.melodiesIn(question.soundOf(EarTestPart.WHOLE).score)

            if (MelodyVariation.ENDING in question.answer) assertNotEquals("$question", from.last().midi, to.last().midi)
            if (MelodyVariation.RHYTHM in question.answer) {
                assertNotEquals("$question", from.take(2).map { it.lengthTick }, to.take(2).map { it.lengthTick })
            }
        }
    }

    @Test
    fun `채점한 뒤 누른 보기는 같은 멜로디를 그 방식으로만 바꿔 들려준다`() {
        questions.forEach { (choices, questions) ->
            questions.forEach { question ->
                val asked = question.melodiesIn(question.soundOf(EarTestPart.WHOLE).score).first()
                choices.forEach { variation ->
                    val (from, to) = question.melodiesIn(question.soundOfAnswer(variation))

                    assertEquals(asked, from)
                    assertEquals(setOf(variation), question.variationsHeardIn(from, to))
                }
            }
        }
    }

    @Test
    fun `풀이는 처음 멜로디에서 시작해 바뀐 것을 하나씩 더해 문제의 멜로디로 끝난다`() {
        questions.values.flatten().forEach { question ->
            val asked = question.melodiesIn(question.soundOf(EarTestPart.WHOLE).score)
            val solved = question.melodiesIn(question.soundOf(EarTestPart.SOLUTION).score)

            assertEquals(asked.first(), solved.first())
            assertEquals(question.stepsOf(asked.last()), question.stepsOf(solved.last()))
            assertEquals(asked.last().map { it.lengthTick }, solved.last().map { it.lengthTick })
            if (question.answer != setOf(MelodyVariation.SAME)) {
                val heard = solved.drop(1).map { question.variationsHeardIn(solved.first(), it) }
                assertEquals((1..question.answer.size).toList(), heard.map { it.size })
            }
        }
    }
}
